package messenger.backend.controllers;

import com.github.springtestdbunit.annotation.ExpectedDatabase;
import com.github.springtestdbunit.assertion.DatabaseAssertionMode;
import messenger.backend.support.BaseRestIntegrationTest;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

class AuthenticationControllerIntegrationTest extends BaseRestIntegrationTest {

    @Test
    @ExpectedDatabase(
            value = "/controllers/auth/registration/after.xml",
            assertionMode = DatabaseAssertionMode.NON_STRICT
    )
    void registerUser_validRequest_returnsUserAndCreatesRecords() throws Exception {
        anonymousHttpAssert.assertApiCall(
                post("/api/auth/register"),
                "controllers/auth/registration/request.json",
                "controllers/auth/registration/response.json",
                "token", "user.id"
        ).andExpect(jsonPath("$.token").isNotEmpty());
    }
}