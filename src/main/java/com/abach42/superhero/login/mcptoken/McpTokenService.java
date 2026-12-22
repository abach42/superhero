package com.abach42.superhero.login.mcptoken;

import com.abach42.superhero.shared.api.ApiException;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class McpTokenService {

    public static final String MCP_TOKEN_NOT_FOUND_MSG = "MCP token not found on id ";

    private final McpTokenRepository repository;

    public McpTokenService(McpTokenRepository repository) {
        this.repository = repository;
    }

    public McpTokenListDto listTokens(String email) {
        Instant now = Instant.now();
        return new McpTokenListDto(repository.findByUserEmailOrderByCreatedAtDesc(email).stream()
                .map(token -> McpTokenDto.fromDomain(token, now))
                .toList());
    }

    /**
     * Revokes an MCP token of the given user, a token of another user is not found.
     */
    @Transactional
    public void revoke(String email, UUID id) {
        McpToken token = repository.findByIdAndUserEmail(id, email).orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, MCP_TOKEN_NOT_FOUND_MSG + id));
        token.revoke(Instant.now());
        repository.save(token);
    }
}
