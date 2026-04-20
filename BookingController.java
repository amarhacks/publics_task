package com.xyz.cinema.controller;

import com.xyz.cinema.dto.*;
import com.xyz.cinema.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
@Tag(name = "Booking Management", description = "APIs for booking and cancelling movie tickets")
public class BookingController {

    private final BookingService bookingService;

    /**
     * WRITE SCENARIO: Book movie tickets by selecting a theatre, timing, and preferred seats.
     * Applies discount rules:
     *   - 50% discount on the third ticket in a single booking
     *   - 20% discount for afternoon shows (12:00 PM – 4:59 PM)
     */
    @PostMapping
    @Operation(summary = "Book movie tickets with automatic discount application")
    public ResponseEntity<BookingResponseDTO> bookTickets(
            @Valid @RequestBody BookingRequestDTO request) {

        BookingResponseDTO booking = bookingService.bookTickets(request);
        return ResponseEntity.ok(booking);
    }

    /**
     * WRITE SCENARIO: Bulk booking
     */
    @PostMapping("/bulk")
    @Operation(summary = "Bulk book tickets for multiple shows or seats")
    public ResponseEntity<List<BookingResponseDTO>> bulkBookTickets(
            @Valid @RequestBody BulkBookingRequestDTO request) {

        List<BookingResponseDTO> bookings = bookingService.bulkBookTickets(request);
        return ResponseEntity.ok(bookings);
    }

    /**
     * WRITE SCENARIO: Bulk cancellation
     */
    @PostMapping("/bulk-cancel")
    @Operation(summary = "Bulk cancel bookings")
    public ResponseEntity<BulkCancellationResponseDTO> bulkCancelBookings(
            @Valid @RequestBody BulkCancellationRequestDTO request) {

        BulkCancellationResponseDTO response = bookingService.bulkCancelBookings(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{bookingId}")
    @Operation(summary = "Get booking details by ID")
    public ResponseEntity<BookingResponseDTO> getBooking(@PathVariable String bookingId) {
        return ResponseEntity.ok(bookingService.getBooking(bookingId));
    }

    @DeleteMapping("/{bookingId}")
    @Operation(summary = "Cancel a booking")
    public ResponseEntity<CancellationResponseDTO> cancelBooking(@PathVariable String bookingId) {
        return ResponseEntity.ok(bookingService.cancelBooking(bookingId));
    }
}
