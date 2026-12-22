package com.abach42.superhero.shared.security;

import com.abach42.superhero.shared.api.PathConfig;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({AppConfiguration.CorsConfigurationProperties.class,
        AppConfiguration.PublicUrlProperties.class})
public class AppConfiguration {

    @ConfigurationProperties(prefix = "com.abach42.superhero.cors")
    public record CorsConfigurationProperties(
            List<String> allowedOrigins,
            List<String> allowedMethods,
            List<String> allowedHeaders,
            List<String> exposedHeaders,
            Boolean allowCredentials,
            Long maxAge) {

    }

    /**
     * Public base url of the application, e.g. {@code https://superhero.example.com}. Issuer and
     * audiences of all tokens derive from it, so a token is only accepted where it was issued for.
     * Set it per deployment, e.g. by env var {@code SUPERHERO_PUBLIC_URL}.
     */
    @ConfigurationProperties(prefix = "com.abach42.superhero.security")
    public record PublicUrlProperties(String publicUrl) {

        public PublicUrlProperties {
            publicUrl = withoutTrailingSlash(publicUrl);
        }

        private static String withoutTrailingSlash(String url) {
            return url.replaceAll("/+$", "");
        }

        public String issuer() {
            return publicUrl;
        }

        /** Audience of a short-lived JWT for the REST API. */
        public String apiAudience() {
            return publicUrl + PathConfig.BASE_URI;
        }

        /** Audience of a long-lived token for the MCP endpoint. */
        public String mcpAudience() {
            return publicUrl + PathConfig.MCP;
        }

        /** Audience of a refresh token: only the refresh endpoint accepts it. */
        public String refreshAudience() {
            return publicUrl + PathConfig.AUTH + "/refresh-token";
        }
    }
}
