package messenger.backend.controllers;

import com.github.springtestdbunit.annotation.DatabaseSetup;
import com.github.springtestdbunit.annotation.ExpectedDatabase;
import com.github.springtestdbunit.assertion.DatabaseAssertionMode;
import com.jayway.jsonpath.JsonPath;
import messenger.backend.support.BaseRestIntegrationTest;
import org.junit.jupiter.api.Test;
import static java.nio.charset.StandardCharsets.UTF_8;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.skyscreamer.jsonassert.JSONCompareMode.NON_EXTENSIBLE;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ChatsControllerIntegrationTest extends BaseRestIntegrationTest {

    @Test
    @DatabaseSetup("/controllers/chats/list/before.xml")
    void getChats_returnsOnlyCurrentUserChats() throws Exception {
        commonHttpAssert.assertApiCall(
                get("/api/chats"),
                null,
                "controllers/chats/list/response.json",
                status().isOk(),
                NON_EXTENSIBLE
        );
    }

    @Test
    @DatabaseSetup("/controllers/chats/history/before.xml")
    void getChatMessages_firstPage_returnsLatestMessagesAndCursor() throws Exception {
        commonHttpAssert.assertApiCall(
                get("/api/chats/10/messages").param("limit", "2"),
                null,
                "controllers/chats/history/first-page/response.json",
                "items[0].createdAt",  "items[1].createdAt"
        );
    }

    @Test
    @DatabaseSetup("/controllers/chats/history/before.xml")
    void getChatMessages_nextPage_returnsRemainingMessageWithoutNextCursor() throws Exception {
        commonHttpAssert.assertApiCall(
                get("/api/chats/10/messages")
                        .param("limit", "2")
                        .param("beforeMessageId", "102"),
                null,
                "controllers/chats/history/next-page/response.json",
                "items[0].createdAt"
        );
    }

    @Test
    @DatabaseSetup("/controllers/chats/create/before.xml")
    @ExpectedDatabase(
            value = "/controllers/chats/create/after.xml",
            assertionMode = DatabaseAssertionMode.NON_STRICT_UNORDERED
    )
    void createChat_validRequest_returnsChatAndAddsItToList()
            throws Exception {
        String responseBody = commonHttpAssert.assertApiCall(
                post("/api/chats"),
                "controllers/chats/create/request.json",
                "controllers/chats/create/response.json",
                status().isOk(),
                NON_EXTENSIBLE,
                "id"
        ).andReturn().getResponse().getContentAsString(UTF_8);

        Number createdChatId = JsonPath.read(responseBody, "$.id");

        commonHttpAssert.assertApiCall(
                        get("/api/chats"),
                        null,
                        null
                )
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(createdChatId))
                .andExpect(jsonPath("$.items[0].members[*].id")
                        .value(containsInAnyOrder(1, 2)));
    }
}