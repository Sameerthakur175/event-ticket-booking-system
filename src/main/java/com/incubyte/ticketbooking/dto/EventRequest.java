package com.incubyte.ticketbooking.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;

public record EventRequest(
        @NotBlank(message = "Event code is required")
        @Size(max = 100)
        String eventCode,

        @NotBlank(message = "Event name is required")
        @Size(max = 255)
        String name,

        @NotBlank(message = "Venue is required")
        @Size(max = 255)
        String venue,

        @NotBlank(message = "Category is required")
        @Size(max = 255)
        String category,

        @NotNull(message = "Event date is required")
        Instant dateTime,

        @NotNull(message = "Ticket price is required")
        @DecimalMin(value = "0.00")
        @Digits(integer = 10, fraction = 2)
        BigDecimal ticketPrice,

        @PositiveOrZero(message = "Seats cannot be negative")
        Integer seatsAvailable
) {
}
