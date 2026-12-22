package com.abach42.superhero.login.token;

import com.abach42.superhero.shared.security.AppConfiguration.PublicUrlProperties;
import com.abach42.superhero.user.ApplicationUserService;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.stereotype.Service;

/**
 * Long-lived token for MCP clients. An MCP client config holds a static bearer token and cannot
 * refresh it, so this token lives longer than a JWT but is only accepted on the MCP endpoint.
 */
@Service
public class McpTokenGenerator extends AbstractTokenGenerator {

    public static final int EXPIRATION_MINUTES = 30 * 24 * 60;

    public McpTokenGenerator(ApplicationUserService applicationUserService,
            JwtEncoder jwtEncoder, PublicUrlProperties publicUrl) {
        super(applicationUserService, jwtEncoder, publicUrl);
    }

    @Override
    String getAudience(PublicUrlProperties publicUrl) {
        return publicUrl.mcpAudience();
    }

    @Override
    public int getExpirationMinutes() {
        return EXPIRATION_MINUTES;
    }
}
