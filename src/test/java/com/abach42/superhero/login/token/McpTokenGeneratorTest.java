package com.abach42.superhero.login.token;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.abach42.superhero.login.mcptoken.McpToken;
import com.abach42.superhero.login.mcptoken.McpTokenRepository;
import com.abach42.superhero.shared.security.AppConfiguration.PublicUrlProperties;
import com.abach42.superhero.user.ApplicationUser;
import com.abach42.superhero.user.ApplicationUserService;
import com.abach42.superhero.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Tags;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

@Tags(value = {@Tag("unit"), @Tag("auth")})
@ExtendWith(MockitoExtension.class)
@DisplayName("MCP Token Generator")
class McpTokenGeneratorTest {

    private static final PublicUrlProperties PUBLIC_URL =
            new PublicUrlProperties("https://localhost:8443");

    @Mock
    private ApplicationUserService applicationUserService;

    @Mock
    private JwtEncoder jwtEncoder;

    @Mock
    private McpTokenRepository mcpTokenRepository;

    private McpTokenGenerator subject;

    @BeforeEach
    void setUp() {
        subject = new McpTokenGenerator(applicationUserService, jwtEncoder, PUBLIC_URL,
                mcpTokenRepository);
    }

    @Test
    @DisplayName("should be issued for the MCP endpoint only")
    void shouldHaveMcpAudience() {
        assertThat(subject.getAudience(PUBLIC_URL)).isEqualTo("https://localhost:8443/mcp");
    }

    @Test
    @DisplayName("should live 30 days")
    void shouldLiveThirtyDays() {
        assertThat(subject.getExpirationMinutes()).isEqualTo(30 * 24 * 60);
    }

    @Test
    @DisplayName("should store the token under its jti with the same expiry, to revoke it later")
    void shouldStoreTokenUnderItsId() {
        ApplicationUser user = new ApplicationUser("user@example.com", "secret", UserRole.USER);
        given(applicationUserService.retrieveUserByEmail("user@example.com")).willReturn(user);
        given(jwtEncoder.encode(any())).willReturn(
                Jwt.withTokenValue("mcp-token").header("alg", "HS256").subject("x").build());

        subject.generateToken(
                UsernamePasswordAuthenticationToken.authenticated("user@example.com", null, null));

        ArgumentCaptor<JwtEncoderParameters> parameters =
                ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(jwtEncoder).encode(parameters.capture());
        JwtClaimsSet claims = parameters.getValue().getClaims();

        ArgumentCaptor<McpToken> stored = ArgumentCaptor.forClass(McpToken.class);
        verify(mcpTokenRepository).save(stored.capture());

        assertThat(stored.getValue().getId().toString()).isEqualTo(claims.getId());
        assertThat(stored.getValue().getCreatedAt()).isEqualTo(claims.getIssuedAt());
        assertThat(stored.getValue().getExpiresAt()).isEqualTo(claims.getExpiresAt());
    }
}
