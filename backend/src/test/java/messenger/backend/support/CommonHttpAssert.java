package messenger.backend.support;

import org.skyscreamer.jsonassert.Customization;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;
import org.skyscreamer.jsonassert.comparator.CustomComparator;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.io.IOException;
import java.util.Arrays;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public record CommonHttpAssert(MockMvc mockMvc, RequestPostProcessor authentication) {

    public ResultActions assertApiCall(
            MockHttpServletRequestBuilder request,
            String requestFile,
            String responseFile,
            String... ignoredPaths
    ) throws Exception {
        return assertApiCall(
                request,
                requestFile,
                responseFile,
                status().isOk(),
                JSONCompareMode.STRICT,
                ignoredPaths
        );
    }

    public ResultActions assertApiCall(
            MockHttpServletRequestBuilder request,
            String requestFile,
            String responseFile,
            ResultMatcher expectedStatus,
            String... ignoredPaths
    ) throws Exception {
        return assertApiCall(
                request,
                requestFile,
                responseFile,
                expectedStatus,
                JSONCompareMode.STRICT,
                ignoredPaths
        );
    }

    public ResultActions assertApiCall(
            MockHttpServletRequestBuilder request,
            String requestFile,
            String responseFile,
            ResultMatcher expectedStatus,
            JSONCompareMode compareMode,
            String... ignoredPaths
    ) throws Exception {
        ResultActions result = mockMvc
                .perform(prepareRequest(request, requestFile))
                .andExpect(expectedStatus);

        if (responseFile != null) {
            result.andExpect(
                    assertJson(responseFile, compareMode, ignoredPaths)
            );
        }

        return result;
    }

    private MockHttpServletRequestBuilder prepareRequest(
            MockHttpServletRequestBuilder request,
            String requestFile
    ) throws IOException {
        if (authentication != null) {
            request.with(authentication);
        }

        if (requestFile != null) {
            request.contentType(APPLICATION_JSON).content(readResource(requestFile));
        }

        return request;
    }

    private ResultMatcher assertJson(
            String responseFile,
            JSONCompareMode compareMode,
            String[] ignoredPaths
    ) throws IOException {
        String expected = readResource(responseFile);

        Customization[] customizations = Arrays.stream(ignoredPaths)
                .map(path -> new Customization(
                        path,
                        (actualValue, expectedValue) -> true
                ))
                .toArray(Customization[]::new);

        CustomComparator comparator =
                new CustomComparator(compareMode, customizations);

        return result -> JSONAssert.assertEquals(
                expected,
                result.getResponse().getContentAsString(UTF_8),
                comparator
        );
    }

    private String readResource(String path) throws IOException {
        return new ClassPathResource(path).getContentAsString(UTF_8);
    }
}