package messenger.backend.controllers;

import com.github.springtestdbunit.annotation.DatabaseSetup;
import messenger.backend.support.BaseRestIntegrationTest;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

class UsersControllerTest extends BaseRestIntegrationTest {

    @Test
    @DatabaseSetup("/controllers/users/search/before.xml")
    void searchUsers_byUsernamePart_returnsOnlyMatchingUsers()
            throws Exception {
        commonHttpAssert.assertApiCall(
                get("/api/users/search")
                        .param("username", "al")
                        .param("limit", "3"),
                null,
                "controllers/users/search/response.json"
        );
    }
}