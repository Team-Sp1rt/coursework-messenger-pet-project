package messenger.backend.controllers;

import messenger.backend.clients.GoogleSafeBrowsingClient;
import messenger.backend.dtos.linksafety.LinkCheckResult;
import messenger.backend.support.BaseRestIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Duration;
import java.util.Set;

import static org.mockito.Mockito.when;
import static org.skyscreamer.jsonassert.JSONCompareMode.NON_EXTENSIBLE;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LinksControllerTest extends BaseRestIntegrationTest {

    @MockitoBean
    private GoogleSafeBrowsingClient safeBrowsingClient;

    @Test
    void checkLink_unavailable_returns503() throws Exception {
        when(safeBrowsingClient.check("https://example.com"))
                .thenReturn(LinkCheckResult.unavailable());

        commonHttpAssert.assertApiCall(
                post("/api/links/check"),
                "link-safety/request.json",
                "link-safety/unavailable/response.json",
                status().isServiceUnavailable()
        );
    }

    @Test
    void checkLink_threatFound_returns200AndThreatTypes() throws Exception {
        when(safeBrowsingClient.check("https://example.com"))
                .thenReturn(LinkCheckResult.threatFound(
                        Set.of("MALWARE", "SOCIAL_ENGINEERING"),
                        Duration.ofMinutes(5)
                ));

        commonHttpAssert.assertApiCall(
                post("/api/links/check"),
                "link-safety/request.json",
                "link-safety/threat-found.json",
                status().isOk(),
                NON_EXTENSIBLE
        );
    }
}
