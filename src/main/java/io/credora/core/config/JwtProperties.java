package io.credora.core.config;

import java.time.Duration;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("credora.jwt")
public record JwtProperties(@NotBlank String issuer, List<@NotBlank String> audience, Duration lifetime,
                            Resource privateKey, Resource publicKey) {

    public static final String CORE_AUDIENCE = "credora-core";

    public JwtProperties {
        if (audience == null || !audience.contains(CORE_AUDIENCE)) {
            throw new IllegalArgumentException("JWT audience must include " + CORE_AUDIENCE);
        }
        audience = List.copyOf(audience);
        if (lifetime.toSeconds() < 1 || lifetime.getNano() != 0) {
            throw new IllegalArgumentException("JWT lifetime must be a positive whole number of seconds");
        }
    }
}
