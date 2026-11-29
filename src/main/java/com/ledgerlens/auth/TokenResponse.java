package com.ledgerlens.auth;

public record TokenResponse(String token, long expiresInSeconds) {
}
