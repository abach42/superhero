package com.abach42.superhero.login.token;

import static org.assertj.core.api.Assertions.assertThat;

import com.abach42.superhero.shared.security.AppConfiguration.PublicUrlProperties;
import com.abach42.superhero.user.ApplicationUserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Tags;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.JwtEncoder;

@Tags(value = {@Tag("unit"), @Tag("auth")})
@ExtendWith(MockitoExtension.class)
@DisplayName("MCP Token Generator")
class McpTokenGeneratorTest {

    @Mock
    private ApplicationUserService applicationUserService;

    @Mock
    private JwtEncoder jwtEncoder;

    @Test
    @DisplayName("should be issued for the MCP endpoint only")
    void shouldHaveMcpAudience() {
        McpTokenGenerator subject = new McpTokenGenerator(applicationUserService, jwtEncoder,
                new PublicUrlProperties("https://localhost:8443"));

        assertThat(subject.getAudience(new PublicUrlProperties("https://localhost:8443")))
                .isEqualTo("https://localhost:8443/mcp");
    }

    @Test
    @DisplayName("should live 30 days")
    void shouldLiveThirtyDays() {
        McpTokenGenerator subject = new McpTokenGenerator(applicationUserService, jwtEncoder,
                new PublicUrlProperties("https://localhost:8443"));

        assertThat(subject.getExpirationMinutes()).isEqualTo(30 * 24 * 60);
    }
}
