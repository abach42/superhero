package com.abach42.superhero.shared.security;

import com.abach42.superhero.login.token.AbstractTokenGenerator;
import com.abach42.superhero.login.token.TokenPurpose;
import com.abach42.superhero.shared.api.PathConfig;
import com.abach42.superhero.shared.security.AppConfiguration.CorsConfigurationProperties;
import java.util.function.Function;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer.FrameOptionsConfig;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    @Order(1)
    SecurityFilterChain apiFilterChain(HttpSecurity http,
            Function<String, CorsConfigurationSource> generateCorsConfig,
            Function<TokenPurpose, AuthorizationManager<RequestAuthorizationContext>> tokenAccess) {
        String securityMatcherPattern = PathConfig.BASE_URI + "/**";

        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .securityMatcher(securityMatcherPattern)
                .cors((cors) -> cors
                        .configurationSource(generateCorsConfig.apply(securityMatcherPattern)))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(PathConfig.BASE_URI + "/auth/refresh-token")
                            .access(tokenAccess.apply(TokenPurpose.REFRESH))
                        .requestMatchers(PathConfig.BASE_URI + "/**")
                            .access(tokenAccess.apply(TokenPurpose.AUTH))
                        .anyRequest().denyAll()
                )
                .oauth2ResourceServer((oauth2) -> oauth2
                        .jwt(Customizer.withDefaults()))
                .httpBasic(Customizer.withDefaults())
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
     * MCP endpoint for AI clients. Accepts only a token of purpose {@link TokenPurpose#MCP}, so
     * neither a short-lived JWT nor a refresh token can be used here, and an MCP token cannot be
     * used on the REST API. Authorization happens here and not per tool, because MCP tool calls
     * may run outside the request thread.
     */
    @Bean
    @Order(0)
    SecurityFilterChain mcpFilterChain(HttpSecurity http,
            Function<TokenPurpose, AuthorizationManager<RequestAuthorizationContext>> tokenAccess) {
        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .securityMatcher(PathConfig.MCP, PathConfig.MCP + "/**")
                .authorizeHttpRequests(authorize -> authorize
                        .anyRequest().access(tokenAccess.apply(TokenPurpose.MCP)))
                .oauth2ResourceServer((oauth2) -> oauth2
                        .jwt(Customizer.withDefaults()));

        return http.build();
    }

    /**
     * Determines access based on a given {@link TokenPurpose}. So a refresh token cannot be used to
     * authorize a normal action, a jwt for authorization cannot be used to renew a token pair, but
     * a refresh token may pass. <br/> Usage:
     * httpSecurity.requestMatchers(...).access(tokenAccess.apply(TokenPurpose.AUTH))
     */
    @Bean
    public Function<TokenPurpose, AuthorizationManager<RequestAuthorizationContext>> tokenAccess() {
        return tokenPurpose -> (authentication, context) -> {
            if (authentication.get() instanceof JwtAuthenticationToken jwtToken) {
                String claimValue = jwtToken.getToken()
                        .getClaimAsString(AbstractTokenGenerator.CLAIM_ALLOWED);
                return new AuthorizationDecision(tokenPurpose.name().equals(claimValue));
            }
            return new AuthorizationDecision(false);
        };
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