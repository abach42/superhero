package com.abach42.superhero.login.mcptoken;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.abach42.superhero.login.token.JwtTokenGenerator;
import com.abach42.superhero.login.token.McpTokenGenerator;
import com.abach42.superhero.login.token.TokenResponseDto;
import com.abach42.superhero.shared.api.PathConfig;
import com.abach42.superhero.testconfiguration.TestContainerConfiguration;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Tags;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Tags(value = {@Tag("integration"), @Tag("mcp"), @Tag("auth")})
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Import(TestContainerConfiguration.class)
class McpTokenIntegrationTest {

    private static final String INITIALIZE = """
            {"jsonrpc":"2.0","id":1,"method":"initialize","params":{
              "protocolVersion":"2025-06-18","capabilities":{},
              "clientInfo":{"name":"test","version":"1.0"}}}
            """;

    private static final String TOKENS = PathConfig.AUTH + "/mcp-tokens";

    private static final Authentication USER =
            UsernamePasswordAuthenticationToken.authenticated("user@example.com", null, null);

    private static final Authentication ADMIN =
            UsernamePasswordAuthenticationToken.authenticated("admin@example.com", null, null);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtTokenGenerator jwtTokenGenerator;

    @Autowired
    private McpTokenGenerator mcpTokenGenerator;

    @Autowired
    private McpTokenRepository mcpTokenRepository;

    @Test
    @DisplayName("Issued MCP token works on /mcp and is listed as active with last use")
    @WithUserDetails("user@example.com")
    void issuedTokenIsUsableAndListed() throws Exception {
        String token = issueMcpToken();

        mockMvc.perform(initialize(token)).andExpect(status().isOk());

        JsonNode listed = findListed(jwtOf(USER), jtiOf(token));
        assertThat(listed.get("active").asBoolean()).isTrue();
        assertThat(listed.get("lastUsedAt").isNull()).isFalse();
        assertThat(listed.get("revokedAt").isNull()).isTrue();
    }

    @Test
    @DisplayName("Revoked MCP token is rejected on /mcp and listed as inactive")
    @WithUserDetails("user@example.com")
    void revokedTokenIsRejected() throws Exception {
        String token = issueMcpToken();
        String jwt = jwtOf(USER);

        mockMvc.perform(delete(TOKENS + "/" + jtiOf(token))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt))
                .andExpect(status().isNoContent());

        mockMvc.perform(initialize(token)).andExpect(status().isUnauthorized());

        JsonNode listed = findListed(jwt, jtiOf(token));
        assertThat(listed.get("active").asBoolean()).isFalse();
        assertThat(listed.get("revokedAt").isNull()).isFalse();
    }

    @Test
    @DisplayName("Nobody can revoke the MCP token of another user")
    @WithUserDetails("user@example.com")
    void foreignTokenCannotBeRevoked() throws Exception {
        String token = issueMcpToken();

        mockMvc.perform(delete(TOKENS + "/" + jtiOf(token))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtOf(ADMIN)))
                .andExpect(status().isNotFound());

        mockMvc.perform(initialize(token)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Revoking an unknown MCP token gives 404")
    @WithUserDetails("user@example.com")
    void unknownTokenCannotBeRevoked() throws Exception {
        mockMvc.perform(delete(TOKENS + "/00000000-0000-0000-0000-000000000000")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtOf(USER)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("A signed MCP token without stored record is rejected on /mcp")
    void tokenWithoutRecordIsRejected() throws Exception {
        String token = mcpTokenGenerator.generateToken(USER);
        mcpTokenRepository.deleteById(UUID.fromString(jtiOf(token)));

        mockMvc.perform(initialize(token)).andExpect(status().isUnauthorized());
    }

    private String issueMcpToken() throws Exception {
        String body = mockMvc.perform(get(PathConfig.AUTH + "/mcp-token"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readValue(body, TokenResponseDto.class).access_token();
    }

    private String jwtOf(Authentication user) {
        return jwtTokenGenerator.generateToken(user);
    }

    private String jtiOf(String token) {
        String payload = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]));
        return objectMapper.readTree(payload).get("jti").asString();
    }

    private JsonNode findListed(String jwt, String id) throws Exception {
        String body = mockMvc.perform(get(TOKENS)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        for (JsonNode listed : objectMapper.readTree(body).get("mcpTokens")) {
            if (listed.get("id").asString().equals(id)) {
                return listed;
            }
        }
        throw new AssertionError("MCP token " + id + " not listed");
    }

    private static MockHttpServletRequestBuilder initialize(String token) {
        return post(PathConfig.MCP)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                .content(INITIALIZE);
    }
}
