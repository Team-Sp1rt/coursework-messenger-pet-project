
package messenger.backend.messaging;

import messenger.backend.support.BaseDatabaseIntegrationTest;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
abstract class BaseWebSocketIntegrationTest extends BaseDatabaseIntegrationTest {

    protected static final long TIMEOUT = 5;

    @LocalServerPort
    protected int port;

    protected WebSocketStompClient stompClient;

    @BeforeEach
    void setUpWebSocketClient() {
        stompClient = new WebSocketStompClient(
                new StandardWebSocketClient()
        );

        stompClient.setMessageConverter(
                new JacksonJsonMessageConverter()
        );
    }

    @AfterEach
    void tearDownWebSocketClient() {
        if (stompClient != null) {
            stompClient.stop();
        }
    }

    protected StompSession connect(String token) throws Exception {
        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add(
                HttpHeaders.AUTHORIZATION,
                "Bearer " + token
        );

        String url = "ws://localhost:" + port + "/ws";

        return stompClient.connectAsync(
                url,
                new WebSocketHttpHeaders(),
                connectHeaders,
                new StompSessionHandlerAdapter() {},
                new Object[0]
        ).get(TIMEOUT, TimeUnit.SECONDS);
    }

    protected <T> CompletableFuture<T> subscribe(
            StompSession session,
            Long chatId,
            String token,
            Class<T> eventClass
    ) {
        CompletableFuture<T> received = new CompletableFuture<>();

        StompHeaders subscribeHeaders = new StompHeaders();

        subscribeHeaders.setDestination(
                "/topic/chats/" + chatId + "/events"
        );

        subscribeHeaders.add(
                HttpHeaders.AUTHORIZATION,
                "Bearer " + token
        );

        session.subscribe(
                subscribeHeaders,
                new StompFrameHandler() {

                    @Override
                    public @NotNull Type getPayloadType(
                            @NotNull StompHeaders headers
                    ) {
                        return eventClass;
                    }

                    @Override
                    public void handleFrame(
                            @NotNull StompHeaders headers,
                            Object payload
                    ) {
                        received.complete(eventClass.cast(payload));
                    }
                }
        );

        return received;
    }

    protected StompHeaders createSendHeaders(
            String destination,
            String token
    ) {
        StompHeaders headers = new StompHeaders();

        headers.setDestination(destination);
        headers.add(
                HttpHeaders.AUTHORIZATION,
                "Bearer " + token
        );

        return headers;
    }

    protected void sendMessage(
            StompSession session,
            Long chatId,
            String token,
            Object request
    ) {
        StompHeaders headers = createSendHeaders(
                "/app/chats/" + chatId + "/messages",
                token
        );

        session.send(headers, request);
    }
}
