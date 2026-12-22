package com.abach42.superhero.login.mcptoken;

import com.abach42.superhero.login.methodsecurity.IsUser;
import com.abach42.superhero.shared.api.ErrorDto;
import com.abach42.superhero.shared.api.PathConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Authentication")
@RestController
@RequestMapping(path = PathConfig.MCP_TOKENS)
@SecurityRequirement(name = "Bearer Authentication")
@IsUser
public class McpTokenController {

    private final McpTokenService mcpTokenService;

    public McpTokenController(McpTokenService mcpTokenService) {
        this.mcpTokenService = mcpTokenService;
    }

    @Operation(summary = "List my MCP tokens")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200", description = "MCP tokens of the logged in user.",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = McpTokenListDto.class)
                    )
            )
    })
    @GetMapping
    public ResponseEntity<McpTokenListDto> listMcpTokens(Authentication authentication) {
        return ResponseEntity.ok(mcpTokenService.listTokens(authentication.getName()));
    }

    @Operation(summary = "Revoke one of my MCP tokens, it is rejected on /mcp from now on")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "MCP token revoked.",
                    content = @Content),
            @ApiResponse(
                    responseCode = "404",
                    description = McpTokenService.MCP_TOKEN_NOT_FOUND_MSG,
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorDto.class)
                    )
            )
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> revokeMcpToken(@PathVariable UUID id,
            Authentication authentication) {
        mcpTokenService.revoke(authentication.getName(), id);
        return ResponseEntity.noContent().build();
    }
}
