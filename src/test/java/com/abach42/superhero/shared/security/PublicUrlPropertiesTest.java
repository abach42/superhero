package com.abach42.superhero.shared.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.abach42.superhero.shared.security.AppConfiguration.PublicUrlProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Tags;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@Tags(value = {@Tag("unit"), @Tag("auth")})
@DisplayName("Public url properties")
class PublicUrlPropertiesTest {

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"https://superhero.example.com", "https://superhero.example.com/",
            "https://superhero.example.com//"})
    @DisplayName("issuer and audiences have no trailing slash")
    void stripsTrailingSlash(String publicUrl) {
        PublicUrlProperties subject = new PublicUrlProperties(publicUrl);

        assertThat(subject.issuer()).isEqualTo("https://superhero.example.com");
        assertThat(subject.apiAudience()).isEqualTo("https://superhero.example.com/api/v1");
        assertThat(subject.mcpAudience()).isEqualTo("https://superhero.example.com/mcp");
        assertThat(subject.refreshAudience())
                .isEqualTo("https://superhero.example.com/api/v1/auth/refresh-token");
    }
}
