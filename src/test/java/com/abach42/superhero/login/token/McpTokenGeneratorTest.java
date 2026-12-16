package com.abach42.superhero.login.token;

import static org.assertj.core.api.Assertions.assertThat;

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
    @DisplayName("should return MCP as allowed action")
    void shouldReturnMcpAsAllowedAction() {
        McpTokenGenerator subject = new McpTokenGenerator(applicationUserService, jwtEncoder);

        assertThat(subject.getAllowedAction()).isEqualTo(TokenPurpose.MCP);
    }

    @Test
    @DisplayName("should live 30 days")
    void shouldLiveThirtyDays() {
        McpTokenGenerator subject = new McpTokenGenerator(applicationUserService, jwtEncoder);

        assertThat(subject.getExpirationMinutes()).isEqualTo(30 * 24 * 60);
    }
}
