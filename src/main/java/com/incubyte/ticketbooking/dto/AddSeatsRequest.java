package com.incubyte.ticketbooking.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AddSeatsRequest(
        @NotNull(message = "Seat count is required")
        @Min(value = 1, message = "At least one seat is required")
        Integer seats
) {
}
