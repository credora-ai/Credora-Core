package io.credora.core.auth.service;

import java.time.Instant;
import java.util.List;

import io.credora.core.auth.dto.LoginRequest;
import io.credora.core.auth.dto.LoginResponse;
import io.credora.core.auth.repository.LoginRepository.LoginUser;
import io.credora.core.config.JwtProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final JwtProperties properties;
    private final AuthenticationManager authenticationManager;
    private final JwtEncoder jwtEncoder;

    public LoginResponse login(LoginRequest request) {
        var authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));
        var user = (LoginUser) authentication.getPrincipal();
        var now = Instant.now();
        var claims = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .subject(user.getUsername())
                .audience(List.copyOf(properties.audience()))
                .claim("user_id", user.getUserId())
                .issuedAt(now)
                .expiresAt(now.plus(properties.lifetime()))
                .claim("roles", user.getRoles())
                .claim("scope", String.join(" ", user.getPermissions()))
                .build();
        var header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        var jwt = jwtEncoder.encode(JwtEncoderParameters.from(header, claims));
        return new LoginResponse(jwt.getTokenValue(), "Bearer", properties.lifetime().toSeconds());
    }
}
