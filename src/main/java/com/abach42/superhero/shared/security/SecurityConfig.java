package com.abach42.superhero.shared.security;

import com.abach42.superhero.login.mcptoken.McpTokenValidator;
import com.abach42.superhero.shared.api.PathConfig;
import com.abach42.superhero.shared.security.AppConfiguration.CorsConfigurationProperties;
import com.abach42.superhero.shared.security.AppConfiguration.PublicUrlProperties;
import java.util.function.Function;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer.FrameOptionsConfig;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * One filter chain per token audience (see {@link PublicUrlProperties}). Each chain decodes bearer
 * tokens with a decoder for its own audience only, so an MCP token is rejected on the REST API, a
 * refresh token everywhere but the refresh endpoint, and so on. A token of a wrong audience fails
 * authentication (401).
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    @Order(1)
    SecurityFilterChain apiFilterChain(HttpSecurity http,
            Function<String, CorsConfigurationSource> generateCorsConfig,
            Function<String, JwtDecoder> audienceJwtDecoder, PublicUrlProperties publicUrl) {
        String securityMatcherPattern = PathConfig.BASE_URI + "/**";

        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .securityMatcher(securityMatcherPattern)
                .cors((cors) -> cors
                        .configurationSource(generateCorsConfig.apply(securityMatcherPattern)))
                .authorizeHttpRequests(authorize -> authorize
                        .anyRequest().authenticated())
                .oauth2ResourceServer((oauth2) -> oauth2
                        .jwt(jwt -> jwt.decoder(audienceJwtDecoder.apply(publicUrl.apiAudience()))))
                .headers((headers) -> headers
                        .frameOptions(FrameOptionsConfig::sameOrigin));

        return http.build();
    }

    /**
     * Token endpoints that issue new tokens from a password login. This chain knows only basic
     * auth, so a bearer token (access, refresh or MCP token) is not read here and cannot be traded
     * for fresh tokens. New tokens from a refresh token come from the refresh endpoint only.
     */
    @Bean
    @Order(0)
    SecurityFilterChain loginFilterChain(HttpSecurity http,
            Function<String, CorsConfigurationSource> generateCorsConfig) {
        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .securityMatcher(PathConfig.AUTH + "/login", PathConfig.AUTH + "/mcp-token")
                .cors((cors) -> cors
                        .configurationSource(generateCorsConfig.apply(PathConfig.AUTH + "/**")))
                .authorizeHttpRequests(authorize -> authorize
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults());

        return http.build();
    }

    /**
     * Refresh endpoint. Accepts only a refresh token, its audience is this endpoint.
     */
    @Bean
    @Order(0)
    SecurityFilterChain refreshFilterChain(HttpSecurity http,
            Function<String, CorsConfigurationSource> generateCorsConfig,
            Function<String, JwtDecoder> audienceJwtDecoder, PublicUrlProperties publicUrl) {
        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .securityMatcher(PathConfig.AUTH + "/refresh-token")
                .cors((cors) -> cors
                        .configurationSource(generateCorsConfig.apply(PathConfig.AUTH + "/**")))
                .authorizeHttpRequests(authorize -> authorize
                        .anyRequest().authenticated())
                .oauth2ResourceServer((oauth2) -> oauth2
                        .jwt(jwt -> jwt.decoder(
                                audienceJwtDecoder.apply(publicUrl.refreshAudience()))));

        return http.build();
    }

    /**
     * MCP endpoint for AI clients. Accepts only an MCP token, its audience is this endpoint, and
     * only while its stored record is active (see {@link McpTokenValidator}), so a user can revoke
     * it. Authorization happens here and not per tool, because MCP tool calls may run outside the
     * request thread.
     */
    @Bean
    @Order(0)
    SecurityFilterChain mcpFilterChain(HttpSecurity http,
            Function<String, JwtDecoder> audienceJwtDecoder, PublicUrlProperties publicUrl,
            McpTokenValidator mcpTokenValidator) {
        JwtDecoder audienceDecoder = audienceJwtDecoder.apply(publicUrl.mcpAudience());
        JwtDecoder mcpTokenDecoder = token -> {
            Jwt jwt = audienceDecoder.decode(token);
            OAuth2TokenValidatorResult result = mcpTokenValidator.validate(jwt);
            if (result.hasErrors()) {
                throw new JwtValidationException("MCP token unknown, revoked or expired",
                        result.getErrors());
            }
            return jwt;
        };

        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .securityMatcher(PathConfig.MCP, PathConfig.MCP + "/**")
                .authorizeHttpRequests(authorize -> authorize
                        .anyRequest().authenticated())
                .oauth2ResourceServer((oauth2) -> oauth2
                        .jwt(jwt -> jwt.decoder(mcpTokenDecoder)));

        return http.build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain errorResourceFilterChain(HttpSecurity http) {
        return http
                .securityMatchers(matchers -> matchers
                        .requestMatchers("/error", "/error/**"))
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(authorize -> authorize
                        .anyRequest().permitAll())
                .build();
    }

    @Bean
    @Order(3)
    SecurityFilterChain documentationResourceFilterChain(HttpSecurity http) {
        http.cors(Customizer.withDefaults())
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/chart.html", "/favicon.ico", "/swagger-ui/**",
                                "/v3/api-docs/**")
                        .permitAll());
        return http.build();
    }

    @Bean
    Function<String, CorsConfigurationSource> generateCorsConfig(CorsConfigurationProperties configurationProperties) {
        return securityMatcherPattern -> {
            CorsConfiguration configuration = new CorsConfiguration();

            configuration.setAllowedOrigins(configurationProperties.allowedOrigins());
            configuration.setAllowedMethods(configurationProperties.allowedMethods());
            configuration.setAllowedHeaders(configurationProperties.allowedHeaders());
            configuration.setExposedHeaders(configurationProperties.exposedHeaders());
            configuration.setAllowCredentials(configurationProperties.allowCredentials());

            configuration.setMaxAge(configurationProperties.maxAge());

            UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
            source.registerCorsConfiguration(securityMatcherPattern, configuration);
            return source;
        };
    }
}