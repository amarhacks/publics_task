package com.xyz.cinema.controller;

import com.xyz.cinema.dto.*;
import com.xyz.cinema.service.ShowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/shows")
@RequiredArgsConstructor
@Tag(name = "Show Management", description = "APIs for browsing and managing movie shows")
public class ShowController {

    private final ShowService showService;

    /**
     * READ SCENARIO: Browse theatres currently running a show (movie selected) in the town,
     * including show timings by a chosen date.
     */
    @GetMapping("/theatres")
    @Operation(summary = "Browse theatres running a movie in a city on a given date")
    public ResponseEntity<List<TheatreShowResponseDTO>> getTheatresByMovieAndCity(
            @RequestParam Long movieId,
            @RequestParam String city,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        List<TheatreShowResponseDTO> results = showService.getTheatresByMovieAndCity(movieId, city, date);
        return ResponseEntity.ok(results);
    }

    /**
     * READ SCENARIO: Booking platform offers in selected cities and theatres
     * Includes discount rules: 50% off 3rd ticket, 20% off afternoon shows
     */
    @GetMapping("/offers")
    @Operation(summary = "Get active offers for a city and theatre")
    public ResponseEntity<List<OfferResponseDTO>> getOffersForCityAndTheatre(
            @RequestParam String city,
            @RequestParam(required = false) Long theatreId) {

        List<OfferResponseDTO> offers = showService.getOffersForCityAndTheatre(city, theatreId);
        return ResponseEntity.ok(offers);
    }

    /**
     * WRITE SCENARIO: Theatres can create shows for the day
     */
    @PostMapping
    @Operation(summary = "Theatre: Create a new show")
    public ResponseEntity<ShowResponseDTO> createShow(
            @Valid @RequestBody CreateShowRequestDTO request) {

        ShowResponseDTO show = showService.createShow(request);
        return ResponseEntity.ok(show);
    }

    /**
     * WRITE SCENARIO: Theatres can update shows
     */
    @PutMapping("/{showId}")
    @Operation(summary = "Theatre: Update an existing show")
    public ResponseEntity<ShowResponseDTO> updateShow(
            @PathVariable Long showId,
            @Valid @RequestBody UpdateShowRequestDTO request) {

        ShowResponseDTO show = showService.updateShow(showId, request);
        return ResponseEntity.ok(show);
    }

    /**
     * WRITE SCENARIO: Theatres can delete shows
     */
    @DeleteMapping("/{showId}")
    @Operation(summary = "Theatre: Delete a show")
    public ResponseEntity<Void> deleteShow(@PathVariable Long showId) {
        showService.deleteShow(showId);
        return ResponseEntity.noContent().build();
    }

    /**
     * WRITE SCENARIO: Theatres can allocate/update seat inventory for a show
     */
    @PutMapping("/{showId}/seats")
    @Operation(summary = "Theatre: Allocate or update seat inventory for a show")
    public ResponseEntity<SeatInventoryResponseDTO> updateSeatInventory(
            @PathVariable Long showId,
            @Valid @RequestBody SeatInventoryRequestDTO request) {

        SeatInventoryResponseDTO response = showService.updateSeatInventory(showId, request);
        return ResponseEntity.ok(response);
    }
}
