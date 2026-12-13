package com.incubyte.ticketbooking.controller;


import com.incubyte.ticketbooking.dto.AddSeatsRequest;
import com.incubyte.ticketbooking.dto.EventRequest;
import com.incubyte.ticketbooking.entity.Event;
import com.incubyte.ticketbooking.service.EventService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Event> createEvent(
            @Valid @RequestBody EventRequest request
    ) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(eventService.createEvent(request));
    }

    @GetMapping
    public List<Event> getUpcomingEvents() {

        return eventService.getUpcomingEvents();
    }

    @GetMapping("/search")
    public List<Event> searchEvents(

            @RequestParam(required = false)
            String name,

            @RequestParam(required = false)
            String venue,

            @RequestParam(required = false)
            String category,

            @RequestParam(required = false)
            Instant startDate,

            @RequestParam(required = false)
            Instant endDate,

            @RequestParam(required = false)
            BigDecimal minPrice,

            @RequestParam(required = false)
            BigDecimal maxPrice
    ) {

        return eventService.searchEvents(
                name,
                venue,
                category,
                startDate,
                endDate,
                minPrice,
                maxPrice
        );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Event updateEvent(
            @PathVariable Long id,
            @Valid @RequestBody EventRequest request
    ) {

        return eventService.updateEvent(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteEvent(
            @PathVariable Long id
    ) {

        eventService.deleteEvent(id);

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/add-seats")
    @PreAuthorize("hasRole('ADMIN')")
    public Event addSeats(
            @PathVariable Long id,
            @Valid @RequestBody AddSeatsRequest request
    ) {

        return eventService.addSeats(
                id,
                request.seats()
        );
    }
}
