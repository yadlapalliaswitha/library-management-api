package com.library.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Auth DTOs as Java records (Java 16+, available in Java 21).
 * Records are immutable and serialise/deserialise cleanly with Jackson.
 */
public class AuthDTO {

    // --- Inbound: login request ---
    public record LoginRequest(
            @NotBlank(message = "Username is required") String username,
            @NotBlank(message = "Password is required") String password
    ) {}

    // --- Inbound: register request ---
    public record RegisterRequest(
            @NotBlank(message = "Username is required") String username,
            @NotBlank(message = "Password is required") String password
    ) {}

    // --- Outbound: JWT response ---
    public record AuthResponse(
            String token,
            String username,
            String role
    ) {}
}