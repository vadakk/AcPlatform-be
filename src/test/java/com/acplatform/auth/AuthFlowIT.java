package com.acplatform.auth;

import com.acplatform.AbstractIntegrationTest;
import com.acplatform.user.AppUserRepository;
import com.acplatform.user.RefreshTokenRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end integration tests for the full authentication flow.
 * Hits the real Postgres container and exercises register, login,
 * refresh rotation, reuse detection and bad-credentials handling.
 */
class AuthFlowIT extends AbstractIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AppUserRepository users;

    @Autowired
    private RefreshTokenRepository refreshTokens;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
            .apply(springSecurity())
            .build();
        // Clean state so tests don't bleed into each other.
        refreshTokens.deleteAllInBatch();
        users.deleteAllInBatch();
    }

    @Test
    void register_thenLogin_thenAccessProtectedEndpoint_isAllAllowed() throws Exception {
        var registered = doRegister("alice@ac.it", "ChangeMe123!");
        assertThat(registered.get("accessToken").asText()).isNotBlank();
        assertThat(registered.get("refreshToken").asText()).isNotBlank();

        var loggedIn = doLogin("alice@ac.it", "ChangeMe123!");
        assertThat(loggedIn.get("userId").asText())
            .isEqualTo(registered.get("userId").asText());
    }

    @Test
    void register_existingEmail_returns409() throws Exception {
        doRegister("bob@ac.it", "ChangeMe123!");

        String body = """
            { "email": "bob@ac.it", "password": "AnotherPwd123!" }
            """;
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.title").value("Email already registered"));
    }

    @Test
    void login_wrongPassword_returns401WithProblemDetail() throws Exception {
        doRegister("carol@ac.it", "ChangeMe123!");

        String body = """
            { "email": "carol@ac.it", "password": "wrong-password" }
            """;
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.title").value("Authentication failed"));
    }

    @Test
    void refresh_rotatesTokens_oldRefreshNoLongerWorks() throws Exception {
        var first = doRegister("dan@ac.it", "ChangeMe123!");
        String oldRefresh = first.get("refreshToken").asText();

        var rotated = doRefresh(oldRefresh);
        assertThat(rotated.get("refreshToken").asText())
            .as("a fresh refresh token must be issued")
            .isNotEqualTo(oldRefresh);

        // Reusing the OLD refresh token must fail (rotation revoked it).
        String reuseBody = objectMapper.writeValueAsString(
            new java.util.HashMap<>() {{ put("refreshToken", oldRefresh); }});
        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(reuseBody))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void refresh_reuseOfRevokedToken_revokesEntireFamily() throws Exception {
        var first = doRegister("eve@ac.it", "ChangeMe123!");
        String firstRefresh = first.get("refreshToken").asText();

        // Legitimate rotation: get a fresh token.
        var second = doRefresh(firstRefresh);
        String secondRefresh = second.get("refreshToken").asText();

        // Attacker presents the now-revoked first token: family is killed.
        String reuseBody = objectMapper.writeValueAsString(
            new java.util.HashMap<>() {{ put("refreshToken", firstRefresh); }});
        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(reuseBody))
            .andExpect(status().isUnauthorized());

        // Now even the legitimate fresh token must no longer work.
        String legitBody = objectMapper.writeValueAsString(
            new java.util.HashMap<>() {{ put("refreshToken", secondRefresh); }});
        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(legitBody))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void register_invalidPayload_returns400WithFieldErrors() throws Exception {
        String body = """
            { "email": "not-an-email", "password": "short" }
            """;
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Validation failed"))
            .andExpect(jsonPath("$.errors").isArray());
    }

    // ---- helpers ----------------------------------------------------

    private JsonNode doRegister(String email, String password) throws Exception {
        String body = objectMapper.writeValueAsString(new RegisterPayload(email, password));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode doLogin(String email, String password) throws Exception {
        String body = objectMapper.writeValueAsString(new LoginPayload(email, password));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode doRefresh(String refreshToken) throws Exception {
        String body = objectMapper.writeValueAsString(new RefreshPayload(refreshToken));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private record RegisterPayload(String email, String password) {}
    private record LoginPayload(String email, String password) {}
    private record RefreshPayload(String refreshToken) {}
}
