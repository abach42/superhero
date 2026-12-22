package com.abach42.superhero.login.token;

import com.abach42.superhero.shared.security.AppConfiguration.PublicUrlProperties;
import com.abach42.superhero.user.ApplicationUserService;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.stereotype.Service;

@Service
public class RefreshTokenGenerator extends AbstractTokenGenerator {

    public RefreshTokenGenerator(ApplicationUserService applicationUserService,
            JwtEncoder jwtEncoder, PublicUrlProperties publicUrl) {
        super(applicationUserService, jwtEncoder, publicUrl);
    }

    @Override
    String getAudience(PublicUrlProperties publicUrl) {
        return publicUrl.refreshAudience();
    }

    @Override
    int getExpirationMinutes() {
        return 120;
    }
}
