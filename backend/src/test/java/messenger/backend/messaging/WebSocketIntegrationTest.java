package messenger.backend.messaging;


import messenger.backend.dtos.*;
import messenger.backend.dtos.requests.EditMessageRequest;
import messenger.backend.dtos.requests.SendMessageRequest;
import messenger.backend.exceptions.repostitories.NoSuchMessageException;
import messenger.backend.generated.model.Message;
import messenger.backend.repositories.*;
import messenger.backend.services.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class WebSocketIntegrationTest extends BaseWebSocketIntegrationTest {

    private record TestData(User user, Long chatId, String token) {}

    @Container
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16")
                    .withDatabaseName("messenger")
                    .withUsername("messenger")
                    .withPassword("messenger");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private AuthorisationRepository authorisationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChatsRepository chatsRepository;

    @Autowired
    private MessagesRepository messagesRepository;

    @Autowired
    private ChatMembersRepository chatMembersRepository;


    @Test
    void connectWithValidJwt_establishesStompSession() throws Exception {
        String token = jwtService.generateAccessToken(42L, "alex");

        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add(HttpHeaders.AUTHORIZATION, "Bearer " + token);

        String url = "ws://localhost:" + port + "/ws";

        StompSession session = stompClient.connectAsync(
                url,
                new WebSocketHttpHeaders(),
                connectHeaders,
                new StompSessionHandlerAdapter() {},
                new Object[0]
        ).get(5, TimeUnit.SECONDS);

        try {
            assertTrue(session.isConnected());
        } finally {
            session.disconnect();
        }
    }

    @Test
    void connectWithoutJwt_doesNotEstablishStompSession() throws Exception {
        StompHeaders connectHeaders = new StompHeaders();

        String url = "ws://localhost:" + port + "/ws";

        CompletableFuture<String> stompError = new CompletableFuture<>();

        StompSessionHandlerAdapter sessionHandler =
                new StompSessionHandlerAdapter() {
                    @Override
                    public void handleFrame(StompHeaders headers, Object payload) {
                        stompError.complete(headers.getFirst("message"));
                    }
                };

        CompletableFuture<StompSession> connection = stompClient.connectAsync(
                url,
                new WebSocketHttpHeaders(),
                connectHeaders,
                sessionHandler);

        ExecutionException exception = assertThrows(ExecutionException.class, () -> connection.get(5, TimeUnit.SECONDS));
        String errorMessage = stompError.get(5, TimeUnit.SECONDS);
        assertTrue(errorMessage.contains("UNAUTHORIZED: JWT is missing"));

    }

    @Test
    void connectWithExpiredJwt_doesNotEstablishStompSession() throws Exception {
        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("42")
                .claim("username", "alex")
                .issuedAt(now.minusSeconds(300))
                .expiresAt(now.minusSeconds(120))
                .build();

        String expiredToken = jwtEncoder
                .encode(JwtEncoderParameters.from(claims))
                .getTokenValue();

        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken);

        String url = "ws://localhost:" + port + "/ws";

        CompletableFuture<String> stompError = new CompletableFuture<>();

        StompSessionHandlerAdapter sessionHandler =
                new StompSessionHandlerAdapter() {
                    @Override
                    public void handleFrame(StompHeaders headers, Object payload) {
                        stompError.complete(headers.getFirst("message"));
                    }
                };

        CompletableFuture<StompSession> connection = stompClient.connectAsync(
                url,
                new WebSocketHttpHeaders(),
                connectHeaders,
                sessionHandler);


        ExecutionException exception = assertThrows(ExecutionException.class, () -> connection.get(5, TimeUnit.SECONDS));
        String errorMessage = stompError.get(5, TimeUnit.SECONDS);
        assertTrue(errorMessage.contains("UNAUTHORIZED: JWT is invalid or expired"));
    }


    @Test
    public void sendMessage_validRequest_savesMessageAndPublishesEvent()
            throws Exception {

        TestData data = createTestData("User3");

        StompSession session = connect(data.token());

        try {
            CompletableFuture<MessageChangedEvent> received = subscribe(
                    session,
                    data.chatId(),
                    data.token(),
                    MessageChangedEvent.class
            );

            StompHeaders sendHeaders = createSendHeaders(
                    "/app/chats/" + data.chatId() + "/messages",
                    data.token()
            );

            session.send(
                    sendHeaders,
                    new SendMessageRequest("Successful test")
            );

            MessageChangedEvent event = received.get(5, TimeUnit.SECONDS);

            assertEquals(ChatEventType.MESSAGE_CREATED, event.type());

            Message message = event.message();

            assertEquals("Successful test", message.getContent());
            assertEquals(data.chatId(), message.getChatId());
            assertEquals(data.user().id(), message.getUserId());

            Long savedUserId = messagesRepository
                    .getUserIDByMessageID(message.getId());

            assertEquals(data.user().id(), savedUserId);
        } finally {
            session.disconnect();
        }
    }


    @Test
    public void editMessage_validRequest_savesMessageAndPublishesEvent()
            throws Exception {

        TestData data = createTestData("User33");

        NewMessage newMessage = new NewMessage(
                data.chatId(),
                data.user().id(),
                "Message"
        );

        messenger.backend.dtos.MessageDto oldMessage =
                messagesRepository.insertNewMessageReturnsMessage(newMessage);

        StompSession session = connect(data.token());

        try {
            CompletableFuture<MessageChangedEvent> received = subscribe(
                    session,
                    data.chatId(),
                    data.token(),
                    MessageChangedEvent.class
            );

            StompHeaders sendHeaders = createSendHeaders(
                    "/app/chats/" + data.chatId()
                            + "/messages/" + oldMessage.id() + "/edit",
                    data.token()
            );

            session.send(
                    sendHeaders,
                    new EditMessageRequest("Successful test")
            );

            MessageChangedEvent event = received.get(5, TimeUnit.SECONDS);

            assertEquals(ChatEventType.MESSAGE_UPDATED, event.type());

            Message message = event.message();

            assertEquals("Successful test", message.getContent());
            assertEquals(data.chatId(), message.getChatId());
            assertEquals(data.user().id(), message.getUserId());
            assertEquals(oldMessage.id(), message.getId());
            assertNotEquals(oldMessage.content(), message.getContent());
        } finally {
            session.disconnect();
        }
    }


    @Test
    public void deleteMessage_validRequest_PublishesEvent()
            throws Exception {

        TestData data = createTestData("User333");

        NewMessage newMessage = new NewMessage(
                data.chatId(),
                data.user().id(),
                "Message"
        );

        messenger.backend.dtos.MessageDto oldMessage =
                messagesRepository.insertNewMessageReturnsMessage(newMessage);

        StompSession session = connect(data.token());

        try {
            CompletableFuture<MessageDeletedEvent> received = subscribe(
                    session,
                    data.chatId(),
                    data.token(),
                    MessageDeletedEvent.class
            );

            StompHeaders sendHeaders = createSendHeaders(
                    "/app/chats/" + data.chatId()
                            + "/messages/" + oldMessage.id() + "/delete",
                    data.token()
            );

            session.send(
                    sendHeaders,
                    new byte[0]
            );

            MessageDeletedEvent event = received.get(5, TimeUnit.SECONDS);

            assertEquals(ChatEventType.MESSAGE_DELETED, event.type());

            assertEquals(data.chatId(), event.chatId());
            assertEquals(oldMessage.id(), event.messageId());

            assertThrows(
                    NoSuchMessageException.class,
                    () -> messagesRepository.getUserIDByMessageID(oldMessage.id())
            );
        } finally {
            session.disconnect();
        }
    }


    private TestData createTestData(String username) throws SQLException {
        Long userId = authorisationRepository
                .insertNewAuthorisationReturnsUserID(username, "333");

        User user = new User(
                userId,
                username,
                "woman",
                LocalDate.of(2003, 1, 25)
        );

        userRepository.insertNewUser(user);

        Long chatId = chatsRepository.insertNewChatReturnsChatID();

        chatMembersRepository.insertNewChatMember(chatId, user.id());

        String token = jwtService.generateAccessToken(
                user.id(),
                user.username()
        );

        return new TestData(user, chatId, token);
    }

}