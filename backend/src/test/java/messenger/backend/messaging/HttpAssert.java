package messenger.backend.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Map;

import messenger.backend.dtos.responses.AuthResponse;
import messenger.backend.generated.model.Chat;
import messenger.backend.generated.model.MessagePage;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import static java.nio.charset.StandardCharsets.UTF_8;


import static org.junit.jupiter.api.Assertions.assertEquals;

public class HttpAssert {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public HttpAssert(
            RestClient restClient,
            ObjectMapper objectMapper
    ) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
    }


    public AuthResponse registerUser(String requestFile) throws IOException {
        String requestBody = new ClassPathResource(requestFile)
                .getContentAsString(UTF_8);

        return restClient.post()
                .uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .exchange((request, response) -> {
                    byte[] responseBody = response.getBody().readAllBytes();

                    assertEquals(
                            HttpStatus.OK.value(),
                            response.getStatusCode().value(),
                            "Unexpected HTTP status. Response body: "
                                    + new String(responseBody)
                    );

                    return objectMapper.readValue(responseBody, AuthResponse.class);
                });
    }

    public Chat createChat(String token, Long memberId) {
        return restClient.post()
                .uri("/api/chats")
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .body(Map.of("memberId", memberId))
                .exchange((request, response) -> {
                    byte[] responseBody = response.getBody().readAllBytes();

                    assertEquals(
                            HttpStatus.OK.value(),
                            response.getStatusCode().value(),
                            "Unexpected HTTP status. Response body: "
                                    + new String(responseBody)
                    );

                    return objectMapper.readValue(responseBody, Chat.class);
                });
    }

    public MessagePage getChatMessages(String token, Long chatId) {
        return restClient.get()
                .uri("/api/chats/{chatId}/messages", chatId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange((request, response) -> {
                    byte[] responseBody = response.getBody().readAllBytes();

                    assertEquals(
                            HttpStatus.OK.value(),
                            response.getStatusCode().value(),
                            "Unexpected HTTP status. Response body: "
                                    + new String(responseBody)
                    );

                    return objectMapper.readValue(responseBody, MessagePage.class);
                });
    }


}