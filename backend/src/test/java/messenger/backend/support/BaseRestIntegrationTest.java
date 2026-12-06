package messenger.backend.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request
        .SecurityMockMvcRequestPostProcessors.jwt;

@AutoConfigureMockMvc
public abstract class BaseRestIntegrationTest extends BaseDatabaseIntegrationTest {

    @Autowired
    protected MockMvc mockMvc;

    protected CommonHttpAssert commonHttpAssert;
    protected CommonHttpAssert anonymousHttpAssert;


    @BeforeEach
    protected void setUpHttpAssert() {
        commonHttpAssert = new CommonHttpAssert(mockMvc, asUser(1L));
        anonymousHttpAssert = new CommonHttpAssert(mockMvc, null);
    }

    protected RequestPostProcessor asUser(long userId) {
        return jwt().jwt(token -> token.subject(Long.toString(userId)));
    }
}