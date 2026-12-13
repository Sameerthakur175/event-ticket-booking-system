package com.incubyte.ticketbooking;


import com.incubyte.ticketbooking.repository.BookingRepository;
import com.incubyte.ticketbooking.repository.EventRepository;
import com.incubyte.ticketbooking.service.EventService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
public class EventServiceTest {

    @Mock
    private EventRepository events;

    @Mock
    private BookingRepository bookings;

    @InjectMocks
    private EventService service;

    @ParameterizedTest
    @CsvSource({
            "-1,",
            ",-1",
            "500,100"
    })
    void rejectsInvalidPrices(
            BigDecimal min,
            BigDecimal max
    ) {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.searchEvents(
                        null,
                        null,
                        null,
                        null,
                        null,
                        min,
                        max
                )
        );

        assertEquals(
                400,
                error.getStatusCode().value()
        );

        verifyNoInteractions(events);
    }

    @Test
    void acceptsZeroPriceForFreeEvents() {

        assertDoesNotThrow(() ->
                service.searchEvents(
                        null,
                        null,
                        null,
                        null,
                        null,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO
                )
        );
    }
}
