package com.abach42.superhero.login.mcptoken;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.AccessMode;
import java.util.List;

@Schema(name = "mcpTokens")
public record McpTokenListDto(
        @Schema(
                title = "MCP tokens",
                description = "MCP tokens of the logged in user, newest first",
                accessMode = AccessMode.READ_ONLY
        )
        List<McpTokenDto> mcpTokens) {

}
