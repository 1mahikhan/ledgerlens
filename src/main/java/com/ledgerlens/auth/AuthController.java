package com.ledgerlens.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ledgerlens.common.ConflictException;
import com.ledgerlens.common.UnauthorizedException;
import com.ledgerlens.user.User;
import com.ledgerlens.user.UserRepository;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;

// no token needed here, so Swagger UI doesn't show the lock on these two
@RestController
@RequestMapping("/api/auth")
@SecurityRequirements
public class AuthController {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthController(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public TokenResponse register(@Valid @RequestBody AuthRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmail(email)) {
            throw new ConflictException("Email is already registered");
        }

        User user = users.save(new User(email, passwordEncoder.encode(request.password())));
        return tokenService.createToken(user);
    }

    // same message for an unknown email and a wrong password, so nobody can check which emails exist
    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody AuthRequest request) {
        String email = request.email().trim().toLowerCase();
        User user = users.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("Wrong email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Wrong email or password");
        }
        return tokenService.createToken(user);
    }
}
