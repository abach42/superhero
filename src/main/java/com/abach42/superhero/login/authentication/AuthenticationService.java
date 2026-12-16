package com.abach42.superhero.login.authentication;

import com.abach42.superhero.login.token.JwtTokenGenerator;
import com.abach42.superhero.login.token.McpTokenGenerator;
import com.abach42.superhero.login.token.RefreshTokenGenerator;
import com.abach42.superhero.login.token.TokenResponseDto;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {

    private final JwtTokenGenerator jwtTokenGenerator;

    private final RefreshTokenGenerator refreshTokenGenerator;

    private final McpTokenGenerator mcpTokenGenerator;

    public AuthenticationService(
            JwtTokenGenerator jwTokenGenerator, RefreshTokenGenerator refreshTokenGenerator,
            McpTokenGenerator mcpTokenGenerator) {
        this.jwtTokenGenerator = jwTokenGenerator;
        this.refreshTokenGenerator = refreshTokenGenerator;
        this.mcpTokenGenerator = mcpTokenGenerator;
    }

    /**
     * A single long-lived token for an MCP client, without refresh token.
     */
    public TokenResponseDto createMcpToken(Authentication authentication) {
        return new TokenResponseDto(
                mcpTokenGenerator.generateToken(authentication),
                TokenResponseDto.TokenType.BEARER,
                mcpTokenGenerator.getExpirationMinutes() * 60,
                null);
    }

    public TokenResponseDto createNewTokenPair(Authentication authentication) {
        String jwt = jwtTokenGenerator.generateToken(authentication);
        String refreshToken = refreshTokenGenerator.generateToken(authentication);

        return new TokenResponseDto(
                jwt,
                TokenResponseDto.TokenType.BEARER,
                jwtTokenGenerator.getExpirationMinutes() * 60,
                refreshToken);
    }
}
