package com.abach42.superhero.login.authentication;

import static com.abach42.superhero.shared.api.PathConfig.AUTH;
import static com.abach42.superhero.shared.api.PathConfig.SUPERHEROES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.abach42.superhero.login.token.JwtTokenGenerator;
import com.abach42.superhero.login.token.McpTokenGenerator;
import com.abach42.superhero.login.token.RefreshTokenGenerator;
import com.abach42.superhero.login.token.TokenResponseDto;
import com.abach42.superhero.testconfiguration.TestContainerConfiguration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Tags;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.annotation.DirtiesContext.ClassMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.util.UriComponentsBuilder;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Tags(value = {@Tag("integration"), @Tag("auth")})
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Import(TestContainerConfiguration.class)
@DirtiesContext(classMode = ClassMode.BEFORE_CLASS)
public class AuthenticationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtTokenGenerator jwtTokenGenerator;

    @Autowired
    private RefreshTokenGenerator refreshTokenGenerator;

    @Autowired
    private McpTokenGenerator mcpTokenGenerator;

    @Test
    @DisplayName("Admin should be able to receive a jwt")
    @WithUserDetails("admin@example.com")
    void testAdminShouldBeAbleToReceiveAJwt() throws Exception {
        performRequest();
    }

    @Test
    @DisplayName("User should be able to receive a jwt")
    @WithUserDetails("user@example.com")
    void testUserShouldBeAbleToReceiveAJwt() throws Exception {
        performRequest();
    }

    private void performRequest() throws Exception {
        String uri = UriComponentsBuilder.fromPath(AUTH)
                .pathSegment("login")
                .toUriString();

        MvcResult result = mockMvc.perform(get(uri).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andDo(print())
                .andReturn();

        String actualResponse = result.getResponse().getContentAsString();

        TokenResponseDto actualTokenPair = objectMapper.readValue(actualResponse,
                TokenResponseDto.class);

        assertThat(actualTokenPair.access_token()).isNotBlank();
        assertThat(actualTokenPair.refresh_token()).isNotBlank();
        assertThat(actualTokenPair.refresh_token()).isNotEqualTo(actualTokenPair.access_token());
    }

    @Test
    @DisplayName("Should get new token with refresh token")
    @WithUserDetails("user@example.com")
    void shouldGetNewTokenWithRefreshToken() throws Exception {
        TokenResponseDto tokenPair = getInitialToken();

        String uri = UriComponentsBuilder.fromPath(AUTH)
                .pathSegment("refresh-token")
                .toUriString();

        MvcResult result = mockMvc.perform(get(uri)
                        .header(HttpHeaders.AUTHORIZATION,
                                "Bearer " + tokenPair.refresh_token()))
                .andExpect(status().isOk())
                .andReturn();

        TokenResponseDto refreshed = objectMapper.readValue(
                result.getResponse().getContentAsString(), TokenResponseDto.class);

        assertThat(refreshed.access_token()).isNotBlank();
        assertThat(refreshed.refresh_token()).isNotBlank();
        assertThat(refreshed.refresh_token()).isNotEqualTo(refreshed.access_token());
    }

    @Test
    @DisplayName("Should reject access token for refresh endpoint, its audience is the REST API")
    @WithUserDetails("user@example.com")
    void shouldRejectAccessTokenForRefreshEndpoint() throws Exception {
        TokenResponseDto tokenPair = getInitialToken();

        String uri = UriComponentsBuilder.fromPath(AUTH)
                .pathSegment("refresh-token")
                .toUriString();

        mockMvc.perform(get(uri)
                        .header(HttpHeaders.AUTHORIZATION,
                                "Bearer " + tokenPair.access_token()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should reject refresh token for REST API, its audience is the refresh endpoint")
    @WithUserDetails("user@example.com")
    void shouldRejectRefreshTokenForRestApi() throws Exception {
        TokenResponseDto tokenPair = getInitialToken();

        mockMvc.perform(get(SUPERHEROES)
                        .header(HttpHeaders.AUTHORIZATION,
                                "Bearer " + tokenPair.refresh_token()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Login anonymous fails")
    @WithAnonymousUser
    public void testGetLoginAnonymousFails() throws Exception {
        String uri = UriComponentsBuilder.fromPath(AUTH)
                .pathSegment("login")
                .toUriString();

        mockMvc.perform(get(uri)
                        .accept(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Get refresh token anonymous fails")
    @WithAnonymousUser
    public void testGetRefreshTokenAnonymousFails() throws Exception {
        String uri = UriComponentsBuilder.fromPath(AUTH)
                .pathSegment("refresh-token")
                .toUriString();

        mockMvc.perform(get(uri)
                        .accept(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isUnauthorized());
    }

    private TokenResponseDto getInitialToken() throws Exception {
        String uri = UriComponentsBuilder.fromPath(AUTH)
                .pathSegment("login")
                .toUriString();

        MvcResult result = mockMvc.perform(get(uri)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readValue(result.getResponse().getContentAsString(),
                TokenResponseDto.class);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"login", "mcp-token"})
    @DisplayName("Token endpoints issue tokens only for a basic login, never for a bearer jwt")
    @WithAnonymousUser
    void tokenEndpointRejectsBearerJwt(String endpoint) throws Exception {
        Authentication user = UsernamePasswordAuthenticationToken.authenticated(
                "user@example.com", null, null);
        String uri = UriComponentsBuilder.fromPath(AUTH).pathSegment(endpoint).toUriString();

        for (String token : new String[]{
                jwtTokenGenerator.generateToken(user),
                refreshTokenGenerator.generateToken(user),
                mcpTokenGenerator.generateToken(user)}) {
            mockMvc.perform(get(uri).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    @DisplayName("OpenAPI shows basic auth for login and mcp-token, bearer for refresh-token")
    @WithAnonymousUser
    void openApiShowsSecurityPerAuthEndpoint() throws Exception {
        String body = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode paths = objectMapper.readTree(body).get("paths");

        assertThat(securityOf(paths, AUTH + "/login")).containsExactly("basicAuth");
        assertThat(securityOf(paths, AUTH + "/mcp-token")).containsExactly("basicAuth");
        assertThat(securityOf(paths, AUTH + "/refresh-token"))
                .containsExactly("Bearer Authentication");
    }

    private static List<String> securityOf(JsonNode paths, String path) {
        List<String> schemes = new ArrayList<>();
        paths.get(path).get("get").get("security")
                .forEach(requirement -> requirement.propertyNames().forEach(schemes::add));
        return schemes;
    }
}
