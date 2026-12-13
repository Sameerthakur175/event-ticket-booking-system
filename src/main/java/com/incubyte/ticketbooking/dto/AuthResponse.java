package com.incubyte.ticketbooking.dto;

public record AuthResponse(
        String token,
        String email,
        String role
) {
}
