package com.abach42.superhero.login.token;

import static com.abach42.superhero.login.authorization.JwtConfig.MAC_ALGORITHM;

import com.abach42.superhero.shared.security.AppConfiguration.PublicUrlProperties;
import com.abach42.superhero.user.ApplicationUserService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

public abstract class AbstractTokenGenerator {

    public static final String CLAIM_AUTHORITIES = "authorities";

    public final ApplicationUserService applicationUserService;

    private final JwtEncoder jwtEncoder;

    private final PublicUrlProperties publicUrl;

    protected Instant now;

    public AbstractTokenGenerator(ApplicationUserService applicationUserService,
            JwtEncoder jwtEncoder, PublicUrlProperties publicUrl) {
        this.applicationUserService = applicationUserService;
        this.jwtEncoder = jwtEncoder;
        this.publicUrl = publicUrl;
    }

    /**
     * The only resource that accepts this token (claim {@code aud}), see
     * {@link PublicUrlProperties}.
     */
    abstract String getAudience(PublicUrlProperties publicUrl);

    abstract int getExpirationMinutes();

    /**
     * Hook for the token id (claim {@code jti}). Random by default, a subclass may store the token
     * under this id to make it revocable.
     */
    String createTokenId(Authentication authentication, Instant issuedAt, Instant expiresAt) {
        return UUID.randomUUID().toString();
    }

    public String generateToken(Authentication authentication) {
        now = Instant.now();
        Instant expiresAt = now.plus(getExpirationMinutes(), ChronoUnit.MINUTES);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(publicUrl.issuer())
                .audience(List.of(getAudience(publicUrl)))
                .id(createTokenId(authentication, now, expiresAt))
                .issuedAt(now)
                .expiresAt(expiresAt)
                .subject(authentication.getName())
                .claim(CLAIM_AUTHORITIES, getRole(authentication))
                .build();

        return this.jwtEncoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MAC_ALGORITHM).build(),
                        claims)).getTokenValue();
    }

    private String getRole(Authentication authentication) {
        // getting roles from database again, and override jwt
        // so that it can be actualized and not kept by
        // JWT -> refresh token -> JWT -> refresh token forever.
        return applicationUserService.retrieveUserByEmail(authentication.getName()).getRole()
                .name();
    }
}