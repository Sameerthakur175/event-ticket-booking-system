package com.incubyte.ticketbooking.service;


import com.incubyte.ticketbooking.dto.EventRequest;
import com.incubyte.ticketbooking.entity.Event;
import com.incubyte.ticketbooking.repository.BookingRepository;
import com.incubyte.ticketbooking.repository.EventRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final BookingRepository bookingRepository;

    @Transactional
    public Event createEvent(EventRequest request) {

        String eventCode = normalize(request.eventCode());

        if (eventRepository.existsByEventCode(eventCode)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Event code already exists"
            );
        }

        if (request.seatsAvailable() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Seats available is required"
            );
        }

        Event event = Event.builder()
                .eventCode(eventCode)
                .name(request.name())
                .venue(request.venue())
                .category(request.category())
                .dateTime(request.dateTime())
                .ticketPrice(request.ticketPrice())
                .seatsAvailable(
                        request.seatsAvailable().longValue()
                )
                .build();

        return eventRepository.saveAndFlush(event);
    }

    @Transactional(readOnly = true)
    public List<Event> getUpcomingEvents() {

        return eventRepository
                .findByDateTimeAfterOrderByDateTimeAsc(
                        Instant.now()
                );
    }

    @Transactional(readOnly = true)
    public List<Event> searchEvents(
            String name,
            String venue,
            String category,
            Instant startDate,
            Instant endDate,
            BigDecimal minPrice,
            BigDecimal maxPrice
    ) {

        if (startDate != null && endDate != null
                && startDate.isAfter(endDate)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid date range"
            );
        }

        validatePriceRange(minPrice, maxPrice);

        Instant now = Instant.now();

        Specification<Event> specification =
                (root, query, cb) -> {

                    List<Predicate> predicates = new ArrayList<>();

                    predicates.add(
                            cb.greaterThan(
                                    root.<Instant>get("dateTime"),
                                    now
                            )
                    );

                    if (name != null && !name.isBlank()) {

                        predicates.add(
                                cb.like(
                                        cb.lower(root.get("name")),
                                        "%" + name.toLowerCase(Locale.ROOT)
                                                + "%"
                                )
                        );
                    }

                    if (venue != null && !venue.isBlank()) {

                        predicates.add(
                                cb.like(
                                        cb.lower(root.get("venue")),
                                        "%" + venue.toLowerCase(Locale.ROOT)
                                                + "%"
                                )
                        );
                    }

                    if (category != null && !category.isBlank()) {

                        predicates.add(
                                cb.equal(
                                        cb.lower(root.get("category")),
                                        category.toLowerCase(Locale.ROOT)
                                )
                        );
                    }

                    if (startDate != null) {

                        predicates.add(
                                cb.greaterThanOrEqualTo(
                                        root.<Instant>get("dateTime"),
                                        startDate
                                )
                        );
                    }

                    if (endDate != null) {

                        predicates.add(
                                cb.lessThanOrEqualTo(
                                        root.<Instant>get("dateTime"),
                                        endDate
                                )
                        );
                    }

                    if (minPrice != null) {

                        predicates.add(
                                cb.greaterThanOrEqualTo(
                                        root.<BigDecimal>get("ticketPrice"),
                                        minPrice
                                )
                        );
                    }

                    if (maxPrice != null) {

                        predicates.add(
                                cb.lessThanOrEqualTo(
                                        root.<BigDecimal>get("ticketPrice"),
                                        maxPrice
                                )
                        );
                    }

                    return cb.and(
                            predicates.toArray(new Predicate[0])
                    );
                };

        return eventRepository.findAll(
                specification,
                Sort.by("dateTime").ascending()
        );
    }

    @Transactional
    public Event updateEvent(
            Long id,
            EventRequest request
    ) {

        Event event = getLockedEvent(id);

        String code = normalize(request.eventCode());

        if (eventRepository.existsByEventCodeAndIdNot(
                code,
                id
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Event code already exists"
            );
        }

        if (request.seatsAvailable() != null
                && request.seatsAvailable().longValue()
                != event.getSeatsAvailable().longValue()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Use the add-seats endpoint to change inventory"
            );
        }

        event.setEventCode(code);
        event.setName(request.name());
        event.setVenue(request.venue());
        event.setCategory(request.category());
        event.setDateTime(request.dateTime());
        event.setTicketPrice(request.ticketPrice());

        return eventRepository.saveAndFlush(event);
    }

    @Transactional
    public void deleteEvent(Long id) {

        Event event = getLockedEvent(id);

        if (bookingRepository.existsByEventId(id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete an event with booking history"
            );
        }

        eventRepository.delete(event);
    }

    @Transactional
    public Event addSeats(Long id, Integer seats) {

        if (seats == null || seats < 1) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Seat count must be positive"
            );
        }

        Event event = getLockedEvent(id);

        event.setSeatsAvailable(
                Math.addExact(
                        event.getSeatsAvailable(),
                        seats.longValue()
                )
        );

        return eventRepository.save(event);
    }

    private Event getLockedEvent(Long id) {

        return eventRepository.findByIdForUpdate(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Event not found"
                        )
                );
    }

    private String normalize(String code) {

        return code.trim().toUpperCase(Locale.ROOT);
    }

    private void validatePriceRange(
            BigDecimal minPrice,
            BigDecimal maxPrice
    ) {

        if ((minPrice != null && minPrice.signum() < 0)
                || (maxPrice != null && maxPrice.signum() < 0)
                || (minPrice != null && maxPrice != null
                && minPrice.compareTo(maxPrice) > 0)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid price range"
            );
        }
    }
}
