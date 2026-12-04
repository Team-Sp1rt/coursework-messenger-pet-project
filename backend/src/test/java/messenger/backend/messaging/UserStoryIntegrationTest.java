package messenger.backend.messaging;

import messenger.backend.dtos.ChatEventType;
import messenger.backend.dtos.MessageChangedEvent;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.testcontainers.utility.DockerImageName;

import java.lang.reflect.Type;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class UserStoryIntegrationTest {

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer(
            DockerImageName.parse("postgres:16")
    )
            .withDatabaseName("messenger")
            .withUsername("messenger")
            .withPassword("messenger");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("jwt.secret", () -> "dGVzdC1zZWNyZXQta2V5LWZvci1pbnRlZ3JhdGlvbi10ZXN0cy0xMjM0NTY=");
    }

    @LocalServerPort
    private int port;

    private RestClient restClient;
    private WebSocketStompClient stompClient;

    @BeforeEach
    void setUp() {
        restClient = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .build();

        stompClient = new WebSocketStompClient(
                new StandardWebSocketClient()
        );
        stompClient.setMessageConverter(
                new JacksonJsonMessageConverter()
        );
    }

    @AfterEach
    void tearDown() {
        stompClient.stop();
    }

    @Test
    void userStory_registerUsersAndCreateChat() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        // Регистрация первого пользователя
        Map<?, ?> firstResponse = registerUser(
                "sender_" + suffix,
                "sender_" + suffix
        );

        assertNotNull(firstResponse);

        String firstToken = (String) firstResponse.get("token");

        Map<?, ?> firstUser = (Map<?, ?>) firstResponse.get("user");
        long firstUserId = ((Number) firstUser.get("id")).longValue();

        // Регистрация второго пользователя
        Map<?, ?> secondResponse = registerUser(
                "receiver_" + suffix,
                "receiver_" + suffix
        );

        assertNotNull(secondResponse);

        String secondToken = (String) secondResponse.get("token");

        Map<?, ?> secondUser = (Map<?, ?>) secondResponse.get("user");
        long secondUserId = ((Number) secondUser.get("id")).longValue();

        // Первый пользователь создаёт личный чат со вторым
        Map<?, ?> chatResponse = restClient.post()
                .uri("/api/chats")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + firstToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("memberId", secondUserId))
                .retrieve()
                .body(Map.class);

        assertNotNull(chatResponse);

        long chatId = ((Number) chatResponse.get("id")).longValue();

        // Подключаем обоих пользователей
        StompSession firstSession = connect(firstToken);
        StompSession secondSession = connect(secondToken);

        try {
            // Второй пользователь подписывается на события чата
            CompletableFuture<MessageChangedEvent> eventFuture =
                    subscribe(secondSession, chatId, secondToken);

            // Первый пользователь отправляет сообщение
            String messageText = "Hello from integration test";

            sendMessage(firstSession, chatId, firstToken, messageText);

            // Ожидаем событие от сервера
            MessageChangedEvent event = eventFuture.get(5, TimeUnit.SECONDS);

            assertEquals(ChatEventType.MESSAGE_CREATED, event.type());
            assertEquals(messageText, event.message().getContent());
            assertEquals(chatId, event.message().getChatId());
            assertEquals(firstUserId, event.message().getUserId());

            // Get chat message history
            Map<?, ?> historyResponse = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/chats/{chatId}/messages")
                            .build(chatId))
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + firstToken)
                    .retrieve()
                    .body(Map.class);

            assertNotNull(historyResponse);

            List<?> messages = (List<?>) historyResponse.get("items");

            assertNotNull(messages);
            assertEquals(1, messages.size());

            Map<?, ?> savedMessage = (Map<?, ?>) messages.getFirst();

            assertEquals(messageText, savedMessage.get("content"));
            assertEquals(chatId, ((Number) savedMessage.get("chatId")).longValue());
            assertEquals(firstUserId, ((Number) savedMessage.get("userId")).longValue());


        } finally {
            firstSession.disconnect();
            secondSession.disconnect();
        }

        // Проверяем результат
        assertNotNull(firstToken);
        assertNotNull(secondToken);
        assertTrue(firstUserId > 0);
        assertTrue(secondUserId > 0);
        assertTrue(chatId > 0);
    }

    private Map<?, ?> registerUser(String username, String login) {
        return restClient.post()
                .uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "username", username,
                        "login", login,
                        "password", "test-password-123",
                        "birthday", "2000-01-01"
                ))
                .retrieve()
                .body(Map.class);
    }

    private StompSession connect(String token) throws Exception {
        StompHeaders headers = new StompHeaders();
        headers.add("Authorization", "Bearer " + token);

        return stompClient.connectAsync(
                "ws://localhost:" + port + "/ws",
                new WebSocketHttpHeaders(),
                headers,
                new StompSessionHandlerAdapter() {}
        ).get(5, TimeUnit.SECONDS);
    }

    private CompletableFuture<MessageChangedEvent> subscribe(
            StompSession session,
            long chatId,
            String token
    ) {
        CompletableFuture<MessageChangedEvent> future = new CompletableFuture<>();

        StompHeaders headers = new StompHeaders();
        headers.setDestination("/topic/chats/" + chatId + "/events");
        headers.add("Authorization", "Bearer " + token);

        session.subscribe(headers, new StompFrameHandler() {
            @Override
            public @NotNull Type getPayloadType(@NotNull StompHeaders headers) {
                return MessageChangedEvent.class;
            }

            @Override
            public void handleFrame(@NotNull StompHeaders headers, Object payload) {
                future.complete((MessageChangedEvent) payload);
            }
        });

        return future;
    }

    private void sendMessage(
            StompSession session,
            long chatId,
            String token,
            String content
    ) {
        StompHeaders headers = new StompHeaders();
        headers.setDestination("/app/chats/" + chatId + "/messages");
        headers.add("Authorization", "Bearer " + token);

        session.send(headers, Map.of("content", content));
    }
}