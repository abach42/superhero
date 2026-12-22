package com.abach42.superhero.login.authorization;

import com.abach42.superhero.shared.security.AppConfiguration.PublicUrlProperties;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.util.List;
import java.util.function.Function;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

@Configuration(proxyBeanMethods = false)
public class JwtConfig {

    public static final MacAlgorithm MAC_ALGORITHM = MacAlgorithm.HS256;

    @Value("${com.abach42.superhero.security.jwt.token-secret}")
    private String tokenSecret;

    @Bean
    JwtEncoder jwtEncoder() {
        return new NimbusJwtEncoder(new ImmutableSecret<>(tokenSecret.getBytes()));
    }

    @Bean
    Function<JwtClaimsSet, JwtEncoderParameters> jwtParamBuilder() {
        return claims -> JwtEncoderParameters.from(JwsHeader.with(MAC_ALGORITHM).build(), claims);
    }

    /**
     * A decoder per audience: it accepts only tokens of this issuer whose {@code aud} contains the
     * given audience, so each filter chain accepts only tokens issued for it. A token for another
     * audience fails authentication (401).
     */
    @Bean
    Function<String, JwtDecoder> audienceJwtDecoder(PublicUrlProperties publicUrl) {
        byte[] bytes = tokenSecret.getBytes();
        SecretKeySpec originalKey = new SecretKeySpec(bytes, 0, bytes.length, "HmacSHA256");

        return audience -> {
            NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(originalKey)
                    .macAlgorithm(MAC_ALGORITHM).build();
            decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                    JwtValidators.createDefaultWithIssuer(publicUrl.issuer()),
                    new JwtClaimValidator<List<String>>(JwtClaimNames.AUD,
                            aud -> aud.contains(audience))));
            return decoder;
        };
    }
}