package com.abach42.superhero.login.token;

import com.abach42.superhero.shared.security.AppConfiguration.PublicUrlProperties;
import com.abach42.superhero.user.ApplicationUserService;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenGenerator extends AbstractTokenGenerator {

    public JwtTokenGenerator(ApplicationUserService applicationUserService,
            JwtEncoder jwtEncoder, PublicUrlProperties publicUrl) {
        super(applicationUserService, jwtEncoder, publicUrl);
    }

    @Override
    String getAudience(PublicUrlProperties publicUrl) {
        return publicUrl.apiAudience();
    }

    @Override
    public int getExpirationMinutes() {
        return 15;
    }
}
