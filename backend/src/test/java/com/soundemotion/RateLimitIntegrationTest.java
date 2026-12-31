package com.soundemotion;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest(properties = {
        "app.security.auth-rate-limit=3",
        "app.security.rate-limit-window-seconds=60"
})
@AutoConfigureMockMvc
class RateLimitIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void repeatedLoginAttemptsReturn429WithRetryAfter() throws Exception {
        MockClient client = MockClient.open(mockMvc);
        String body = new ObjectMapper().writeValueAsString(Map.of("email", "nobody@example.com", "password", "wrong-pass"));

        for (int i = 0; i < 3; i++) {
            client.send(post("/api/v1/auth/login").contentType("application/json").content(body))
                    .andExpect(status().isUnauthorized());
        }
        client.send(post("/api/v1/auth/login").contentType("application/json").content(body))
                .andExpect(status().isTooManyRequests())
                .andExpect(result -> {
                    String retryAfter = result.getResponse().getHeader("Retry-After");
                    assertThat(retryAfter).isNotNull();
                    assertThat(Long.parseLong(retryAfter)).isBetween(1L, 60L);
                    try {
                        assertThat(objectMapper().readTree(result.getResponse().getContentAsString()).path("error").path("code").asText())
                                .isEqualTo("RATE_LIMITED");
                    } catch (Exception e) {
                        throw new AssertionError(e);
                    }
                });
    }

    private ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}
