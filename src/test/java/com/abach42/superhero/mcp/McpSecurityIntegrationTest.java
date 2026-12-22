package com.abach42.superhero.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.abach42.superhero.login.token.JwtTokenGenerator;
import com.abach42.superhero.login.token.McpTokenGenerator;
import com.abach42.superhero.login.token.TokenResponseDto;
import com.abach42.superhero.shared.api.PathConfig;
import com.abach42.superhero.testconfiguration.TestContainerConfiguration;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.ObjectMapper;

@Tags(value = {@Tag("integration"), @Tag("mcp"), @Tag("auth")})
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Import(TestContainerConfiguration.class)
class McpSecurityIntegrationTest {

    private static final String INITIALIZE = """
            {"jsonrpc":"2.0","id":1,"method":"initialize","params":{
              "protocolVersion":"2025-06-18","capabilities":{},
              "clientInfo":{"name":"test","version":"1.0"}}}
            """;

    private static final Authentication USER =
            UsernamePasswordAuthenticationToken.authenticated("user@example.com", null, null);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private McpTokenGenerator mcpTokenGenerator;

    @Autowired
    private JwtTokenGenerator jwtTokenGenerator;

    private static MockHttpServletRequestBuilder initialize() {
        return post(PathConfig.MCP)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                .content(INITIALIZE);
    }

    @Test
    @DisplayName("MCP endpoint rejects requests without token")
    void rejectsWithoutToken() throws Exception {
        mockMvc.perform(initialize()).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("MCP endpoint rejects a normal API jwt, its audience is the REST API")
    void rejectsApiJwt() throws Exception {
        String jwt = jwtTokenGenerator.generateToken(USER);

        mockMvc.perform(initialize().header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("MCP endpoint accepts an MCP token")
    void acceptsMcpToken() throws Exception {
        String token = mcpTokenGenerator.generateToken(USER);

        mockMvc.perform(initialize().header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("MCP token lists all read-only tools")
    void listsTools() throws Exception {
        String auth = "Bearer " + mcpTokenGenerator.generateToken(USER);

        String sessionId = mockMvc.perform(initialize().header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isOk())
                .andReturn().getResponse().getHeader("Mcp-Session-Id");

        mockMvc.perform(mcpPost(auth, sessionId,
                        "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}"))
                .andExpect(status().is2xxSuccessful());

        MvcResult pending = mockMvc.perform(mcpPost(auth, sessionId,
                        "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\"}"))
                .andReturn();
        String body = pending.getRequest().isAsyncStarted()
                ? mockMvc.perform(asyncDispatch(pending)).andReturn().getResponse()
                .getContentAsString()
                : pending.getResponse().getContentAsString();

        assertThat(body).contains("list_superheroes", "get_superhero", "list_skills",
                "get_skill_profiles", "search_similar_superheroes", "recommend_team",
                "recommend_team_explained");
    }

    private static MockHttpServletRequestBuilder mcpPost(String auth, String sessionId,
            String json) {
        return post(PathConfig.MCP)
                .header(HttpHeaders.AUTHORIZATION, auth)
                .header("Mcp-Session-Id", sessionId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                .content(json);
    }

    @Test
    @DisplayName("REST API rejects an MCP token, its audience is the MCP endpoint")
    void apiRejectsMcpToken() throws Exception {
        String token = mcpTokenGenerator.generateToken(USER);

        mockMvc.perform(get(PathConfig.SUPERHEROES)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Logged in user receives an MCP token without refresh token")
    @WithUserDetails("user@example.com")
    void userReceivesMcpToken() throws Exception {
        String body = mockMvc.perform(get(PathConfig.AUTH + "/mcp-token"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        TokenResponseDto token = objectMapper.readValue(body, TokenResponseDto.class);

        assertThat(token.access_token()).isNotBlank();
        assertThat(token.refresh_token()).isNull();
        assertThat(token.expires_in()).isEqualTo(McpTokenGenerator.EXPIRATION_MINUTES * 60);
    }
}
