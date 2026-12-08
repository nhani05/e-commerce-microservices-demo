package com.techie.microservices.order.dto;

import java.time.Instant;

public record AccountDtos() {
    public record RegisterRequest(
            String email,
            String firstName,
            String lastName,
            String phone,
            String address,
            String password,
            String memberTier
    ) {
    }

    public record LoginRequest(
            String email,
            String password
    ) {
    }

    public record ProfileUpdateRequest(
            String firstName,
            String lastName,
            String phone,
            String address,
            String memberTier
    ) {
    }

    public record AccountProfileResponse(
            Long id,
            String email,
            String firstName,
            String lastName,
            String phone,
            String address,
            String role,
            String memberTier,
            Instant createdAt
    ) {
    }
}
