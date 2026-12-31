package com.soundemotion;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.soundemotion.user.UserEntity;
import com.soundemotion.user.UserRepository;
import com.soundemotion.user.UserRole;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
class AuthAndCommentIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    UserRepository userRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Test
    void csrfAndOriginProtectionAreEnforced() throws Exception {
        MockClient client = MockClient.open(mockMvc);
        String email = uniqueEmail();

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content(registerJson(email, "夜航听众", "password123")))
                .andExpect(status().isForbidden())
                .andExpect(jsonError("CSRF_INVALID"));

        client.send(post("/api/v1/auth/register")
                        .header("Origin", "https://evil.example.com")
                        .contentType("application/json")
                        .content(registerJson(email, "夜航听众", "password123")))
                .andExpect(status().isForbidden())
                .andExpect(jsonError("CSRF_INVALID"));
    }

    @Test
    void registrationLoginSessionRotationAndLogoutWork() throws Exception {
        MockClient client = MockClient.open(mockMvc);
        String email = uniqueEmail();

        client.send(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content(registerJson("  " + email.toUpperCase() + "  ", "  夜航听众  ", "password123")))
                .andExpect(status().isCreated())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.email").value(email))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.displayName").value("夜航听众"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.role").value("USER"));

        UserEntity stored = userRepository.findByEmail(email).orElseThrow();
        assertThat(stored.getPasswordHash()).startsWith("$2").isNotEqualTo("password123");

        client.send(get("/api/v1/auth/me"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.authenticated").value(true))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.user.email").value(email));

        MockClient duplicate = MockClient.open(mockMvc);
        duplicate.send(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content(registerJson(email, "另一个昵称", "password123")))
                .andExpect(status().isConflict())
                .andExpect(jsonError("EMAIL_ALREADY_EXISTS"));

        client.send(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content(registerJson(uniqueEmail(), "a", "short")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonError("VALIDATION_ERROR"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.error.details.length()").value(2));

        MockClient loginClient = MockClient.open(mockMvc);
        loginClient.send(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content(loginJson(email, "wrong-password")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonError("INVALID_CREDENTIALS"));
        loginClient.send(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content(loginJson(uniqueEmail(), "wrong-password")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonError("INVALID_CREDENTIALS"));

        loginClient.send(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content(loginJson(email, "password123")))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.id").value(stored.getId()));

        String sessionIdBefore = loginClient.session().getId();
        loginClient.send(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content(loginJson(email, "password123")))
                .andExpect(status().isOk());
        assertThat(loginClient.session()).isNotNull();
        assertThat(loginClient.session().getId()).isNotEqualTo(sessionIdBefore);

        loginClient.send(post("/api/v1/auth/logout"))
                .andExpect(status().isNoContent())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string(""));
        assertThat(loginClient.session()).isNull();
    }

    @Test
    void commentPermissionsOwnershipCountAndValidationWork() throws Exception {
        MockClient author = MockClient.open(mockMvc);
        MockClient other = MockClient.open(mockMvc);
        register(author, "白昼漫游");
        register(other, "木漏日光");

        long initialCount = trackCommentCount("lemon");
        String commentId = author.send(post("/api/v1/tracks/trk_lemon/comments")
                        .contentType("application/json")
                        .content(commentJson("  <script>alert(1)</script> 雨夜很好听  ")))
                .andExpect(status().isCreated())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.canDelete").value(true))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.content").value("<script>alert(1)</script> 雨夜很好听"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        JsonNode created = objectMapper.readTree(commentId).path("data");
        assertThat(created.path("author").has("email")).isFalse();
        assertThat(trackCommentCount("lemon")).isEqualTo(initialCount + 1);

        mockMvc.perform(get("/api/v1/tracks/trk_lemon/comments"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data[0].canDelete").value(false));

        other.send(delete("/api/v1/comments/" + created.path("id").asText()))
                .andExpect(status().isForbidden())
                .andExpect(jsonError("FORBIDDEN"));

        MockClient unauthenticated = MockClient.open(mockMvc);
        unauthenticated.send(post("/api/v1/tracks/trk_lemon/comments")
                        .contentType("application/json").content(commentJson("未登录")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonError("UNAUTHORIZED"));
        unauthenticated.send(delete("/api/v1/comments/" + created.path("id").asText()))
                .andExpect(status().isUnauthorized());

        String adminEmail = uniqueEmail();
        userRepository.save(new UserEntity("usr_test_admin_" + UUID.randomUUID().toString().substring(0, 6),
                adminEmail, "策展管理员", passwordEncoder.encode("adminpass123"), UserRole.ADMIN, Instant.now()));
        MockClient admin = MockClient.open(mockMvc);
        admin.send(post("/api/v1/auth/login")
                        .contentType("application/json").content(loginJson(adminEmail, "adminpass123")))
                .andExpect(status().isOk());
        admin.send(delete("/api/v1/comments/" + created.path("id").asText()))
                .andExpect(status().isNoContent())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string(""));
        assertThat(trackCommentCount("lemon")).isEqualTo(initialCount);

        author.send(post("/api/v1/tracks/trk_lemon/comments")
                        .contentType("application/json").content(commentJson("第二条")))
                .andExpect(status().isCreated());
        JsonNode list = objectMapper.readTree(author.send(get("/api/v1/tracks/trk_lemon/comments"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data");
        String ownId = list.get(0).path("id").asText();
        author.send(delete("/api/v1/comments/" + ownId)).andExpect(status().isNoContent());
        author.send(delete("/api/v1/comments/" + ownId)).andExpect(status().isNotFound()).andExpect(jsonError("COMMENT_NOT_FOUND"));
        assertThat(trackCommentCount("lemon")).isEqualTo(initialCount);

        author.send(post("/api/v1/tracks/trk_lemon/comments")
                        .contentType("application/json").content(commentJson("   ")))
                .andExpect(status().isBadRequest()).andExpect(jsonError("VALIDATION_ERROR"));
        author.send(post("/api/v1/tracks/trk_lemon/comments")
                        .contentType("application/json").content(commentJson("a".repeat(501))))
                .andExpect(status().isBadRequest()).andExpect(jsonError("VALIDATION_ERROR"));
        author.send(post("/api/v1/tracks/trk_missing/comments")
                        .contentType("application/json").content(commentJson("不存在的作品")))
                .andExpect(status().isNotFound()).andExpect(jsonError("TRACK_NOT_FOUND"));
        author.send(post("/api/v1/tracks/trk_lemon/comments")
                        .contentType("text/plain").content("plain"))
                .andExpect(status().isUnsupportedMediaType()).andExpect(jsonError("UNSUPPORTED_MEDIA_TYPE"));

        String oversized = "{\"content\":\"" + "长".repeat(1500) + "\"}";
        author.send(post("/api/v1/tracks/trk_lemon/comments")
                        .contentType("application/json").content(oversized))
                .andExpect(status().isPayloadTooLarge()).andExpect(jsonError("PAYLOAD_TOO_LARGE"));
    }

    @Test
    void cursorPaginationIsStableWithoutDuplicates() throws Exception {
        MockClient client = MockClient.open(mockMvc);
        register(client, "漫游者");
        String trackId = "trk_komorebi";

        for (int i = 0; i < 5; i++) {
            client.send(post("/api/v1/tracks/" + trackId + "/comments")
                            .contentType("application/json").content(commentJson("分页测试 " + i)))
                    .andExpect(status().isCreated());
        }

        JsonNode page1 = objectMapper.readTree(client.send(get("/api/v1/tracks/" + trackId + "/comments?limit=2"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertThat(page1.path("meta").path("hasMore").asBoolean()).isTrue();
        String cursor = page1.path("meta").path("nextCursor").asText();
        assertThat(cursor).isNotBlank();

        client.send(post("/api/v1/tracks/" + trackId + "/comments")
                .contentType("application/json").content(commentJson("新评论不应挤乱游标"))).andExpect(status().isCreated());

        Set<String> seen = new HashSet<>();
        List<String> previousTimestamps = new ArrayList<>();
        String nextCursor = cursor;
        // Collect page 1 ids separately, then traverse remaining pages.
        for (JsonNode node : page1.path("data")) {
            seen.add(node.path("id").asText());
            previousTimestamps.add(node.path("createdAt").asText());
        }
        boolean firstPage = true;
        while (nextCursor != null) {
            JsonNode page = objectMapper.readTree(client.send(get("/api/v1/tracks/" + trackId + "/comments?limit=2&cursor=" + nextCursor))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
            List<String> timestamps = new ArrayList<>();
            for (JsonNode node : page.path("data")) {
                assertThat(seen.add(node.path("id").asText())).as("cursor pages must not duplicate IDs").isTrue();
                timestamps.add(node.path("createdAt").asText());
            }
            if (!timestamps.isEmpty()) {
                assertThat(page.path("data").get(page.path("data").size() - 1).path("createdAt").asText())
                        .isLessThanOrEqualTo(timestamps.get(0));
            }
            previousTimestamps.addAll(timestamps);
            nextCursor = page.path("meta").path("hasMore").asBoolean() ? page.path("meta").path("nextCursor").asText() : null;
            firstPage = false;
        }
        // At least the 5 original comments plus the inserted one exist; pages fetched before insertion stay consistent.
        assertThat(seen.size()).isGreaterThanOrEqualTo(5);
        assertThat(firstPage).isFalse();
    }

    private void register(MockClient client, String displayName) throws Exception {
        client.send(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content(registerJson(uniqueEmail(), displayName, "password123")))
                .andExpect(status().isCreated());
    }

    private long trackCommentCount(String slug) throws Exception {
        String json = mockMvc.perform(get("/api/v1/tracks/" + slug))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(json).path("data").path("commentCount").asLong();
    }

    private static org.springframework.test.web.servlet.ResultMatcher jsonError(String code) {
        return org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.error.code").value(code);
    }

    private static String uniqueEmail() {
        return "listener_" + UUID.randomUUID().toString().substring(0, 10) + "@example.com";
    }

    private static String registerJson(String email, String name, String password) throws Exception {
        return new ObjectMapper().writeValueAsString(java.util.Map.of("email", email, "displayName", name, "password", password));
    }

    private static String loginJson(String email, String password) throws Exception {
        return new ObjectMapper().writeValueAsString(java.util.Map.of("email", email, "password", password));
    }

    private static String commentJson(String content) throws Exception {
        return new ObjectMapper().writeValueAsString(java.util.Map.of("content", content));
    }
}
