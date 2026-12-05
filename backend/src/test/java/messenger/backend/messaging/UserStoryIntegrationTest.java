package messenger.backend.messaging;

import messenger.backend.dtos.ChatEventType;
import messenger.backend.dtos.MessageChangedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

import messenger.backend.dtos.responses.AuthResponse;
import messenger.backend.generated.model.Chat;
import messenger.backend.generated.model.Message;
import messenger.backend.generated.model.MessagePage;

import org.springframework.messaging.simp.stomp.StompSession;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.testcontainers.utility.DockerImageName;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class UserStoryIntegrationTest extends BaseWebSocketIntegrationTest {
    private static final String FIRST_USERNAME = "sender";
    private static final String FIRST_LOGIN = "sender";

    private static final String SECOND_USERNAME = "receiver";
    private static final String SECOND_LOGIN = "receiver";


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


    private HttpAssert httpAssert;

    @BeforeEach
    void setUp() {
        RestClient restClient = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .build();

        httpAssert = new HttpAssert(
                restClient,
                new ObjectMapper().findAndRegisterModules()
        );
    }


    @Test
    void userStory_registerUsersAndCreateChat() throws Exception {

        // Регистрация первого пользователя
        AuthResponse firstResponse = httpAssert.registerUser(
                FIRST_USERNAME,
                FIRST_LOGIN
        );

        assertNotNull(firstResponse);

        String firstToken = firstResponse.token();
        long firstUserId = firstResponse.user().id();


        // Регистрация второго пользователя
        AuthResponse secondResponse = httpAssert.registerUser(
                SECOND_USERNAME,
                SECOND_LOGIN
        );

        assertNotNull(secondResponse);

        String secondToken = secondResponse.token();
        long secondUserId = secondResponse.user().id();


        // Первый пользователь создаёт личный чат со вторым
        Chat chat = httpAssert.createChat(firstToken, secondUserId);

        assertNotNull(chat);

        long chatId = chat.getId();


        // Подключаем обоих пользователей
        StompSession firstSession = connect(firstToken);
        StompSession secondSession = connect(secondToken);

        try {
            // Второй пользователь подписывается на события чата
            CompletableFuture<MessageChangedEvent> eventFuture =
                    subscribe(
                            secondSession,
                            chatId,
                            secondToken,
                            MessageChangedEvent.class
                    );

            // Первый пользователь отправляет сообщение
            String messageText = "Hello from integration test";

            sendMessage(
                    firstSession,
                    chatId,
                    firstToken,
                    Map.of("content", messageText)
            );

            // Ожидаем событие от сервера
            MessageChangedEvent event = eventFuture.get(5, TimeUnit.SECONDS);

            assertEquals(ChatEventType.MESSAGE_CREATED, event.type());
            assertEquals(messageText, event.message().getContent());
            assertEquals(chatId, event.message().getChatId());
            assertEquals(firstUserId, event.message().getUserId());

            // Get chat message history
            MessagePage historyResponse = httpAssert.getChatMessages(
                    firstToken,
                    chatId
            );

            assertNotNull(historyResponse);

            List<Message> messages = historyResponse.getItems();

            assertNotNull(messages);

            Message expectedMessage = event.message();

            assertThat(historyResponse.getItems())
                    .containsExactly(expectedMessage);


        } finally {
            firstSession.disconnect();
            secondSession.disconnect();
        }

    }

}