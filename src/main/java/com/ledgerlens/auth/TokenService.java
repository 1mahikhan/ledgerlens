package com.ledgerlens.auth;

import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import com.ledgerlens.user.User;

@Service
public class TokenService {

    private final JwtEncoder encoder;
    private final long hours;

    public TokenService(JwtEncoder encoder, @Value("${ledgerlens.jwt.hours}") long hours) {
        this.encoder = encoder;
        this.hours = hours;
    }

    // the subject is the user id, controllers read it back to know who is calling
    public TokenResponse createToken(User user) {
        Instant now = Instant.now();
        long seconds = hours * 3600;

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("ledgerlens")
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(seconds))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new TokenResponse(token, seconds);
    }
}
