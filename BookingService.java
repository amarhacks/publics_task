package com.xyz.cinema.service;

import com.xyz.cinema.dto.*;
import com.xyz.cinema.exception.*;
import com.xyz.cinema.model.*;
import com.xyz.cinema.repository.*;
import com.xyz.cinema.strategy.DiscountStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService {

    private final BookingRepository bookingRepository;
    private final ShowRepository showRepository;
    private final SeatRepository seatRepository;
    private final PaymentService paymentService;
    private final List<DiscountStrategy> discountStrategies; // injected by Spring (ordered)

    // Afternoon show window: 12:00 PM to 4:59 PM
    private static final LocalTime AFTERNOON_START = LocalTime.of(12, 0);
    private static final LocalTime AFTERNOON_END   = LocalTime.of(16, 59);

    /**
     * Books tickets for a show, applying all applicable discount strategies.
     * Uses an optimistic-lock on SeatInventory to prevent double-booking.
     */
    @Transactional
    public BookingResponseDTO bookTickets(BookingRequestDTO request) {

        Show show = showRepository.findById(request.getShowId())
                .orElseThrow(() -> new ResourceNotFoundException("Show not found: " + request.getShowId()));

        // Validate and lock requested seats
        List<Seat> seats = seatRepository.findAllByShowIdAndSeatNumbersForUpdate(
                request.getShowId(), request.getSeatNumbers());

        validateSeatAvailability(seats, request.getSeatNumbers());

        // Calculate pricing with discount chain
        PricingResult pricingResult = applyDiscounts(show, seats, request.getUserId());

        // Persist booking
        Booking booking = Booking.builder()
                .bookingReference(UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .userId(request.getUserId())
                .show(show)
                .seats(seats)
                .baseAmount(pricingResult.getBaseAmount())
                .discountAmount(pricingResult.getTotalDiscount())
                .finalAmount(pricingResult.getFinalAmount())
                .appliedDiscounts(pricingResult.getAppliedDiscountDescriptions())
                .status(BookingStatus.PENDING_PAYMENT)
                .build();

        seats.forEach(s -> s.setStatus(SeatStatus.LOCKED));
        bookingRepository.save(booking);

        // Initiate payment
        PaymentInitiationResult payment = paymentService.initiate(booking.getId(), pricingResult.getFinalAmount());

        log.info("Booking created: {} for user {} | Final amount: {} | Discounts: {}",
                booking.getBookingReference(), request.getUserId(),
                pricingResult.getFinalAmount(), pricingResult.getAppliedDiscountDescriptions());

        return BookingResponseDTO.from(booking, payment.getPaymentUrl());
    }

    /**
     * Applies each registered DiscountStrategy in order.
     * Each strategy decides if it's applicable and returns the discounted amount.
     */
    private PricingResult applyDiscounts(Show show, List<Seat> seats, String userId) {

        BigDecimal baseAmount = seats.stream()
                .map(Seat::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal runningAmount = baseAmount;
        List<String> appliedDescriptions = new ArrayList<>();

        DiscountContext context = DiscountContext.builder()
                .show(show)
                .seats(seats)
                .userId(userId)
                .showTime(show.getStartTime().toLocalTime())
                .isAfternoonShow(isAfternoonShow(show.getStartTime().toLocalTime()))
                .build();

        for (DiscountStrategy strategy : discountStrategies) {
            if (strategy.isApplicable(context, runningAmount)) {
                DiscountResult result = strategy.apply(context, runningAmount);
                runningAmount = result.getDiscountedAmount();
                appliedDescriptions.add(result.getDescription());
            }
        }

        return PricingResult.builder()
                .baseAmount(baseAmount)
                .totalDiscount(baseAmount.subtract(runningAmount))
                .finalAmount(runningAmount)
                .appliedDiscountDescriptions(appliedDescriptions)
                .build();
    }

    private boolean isAfternoonShow(LocalTime showTime) {
        return !showTime.isBefore(AFTERNOON_START) && !showTime.isAfter(AFTERNOON_END);
    }

    private void validateSeatAvailability(List<Seat> seats, List<String> requested) {
        Set<String> found = seats.stream().map(Seat::getSeatNumber).collect(Collectors.toSet());
        Set<String> requestedSet = new HashSet<>(requested);

        if (!found.containsAll(requestedSet)) {
            requestedSet.removeAll(found);
            throw new ResourceNotFoundException("Seats not found: " + requestedSet);
        }

        List<String> unavailable = seats.stream()
                .filter(s -> s.getStatus() != SeatStatus.AVAILABLE)
                .map(Seat::getSeatNumber)
                .collect(Collectors.toList());

        if (!unavailable.isEmpty()) {
            throw new SeatNotAvailableException("Seats already booked or locked: " + unavailable);
        }
    }

    @Transactional
    public List<BookingResponseDTO> bulkBookTickets(BulkBookingRequestDTO request) {
        return request.getBookings().stream()
                .map(this::bookTickets)
                .collect(Collectors.toList());
    }

    @Transactional
    public BulkCancellationResponseDTO bulkCancelBookings(BulkCancellationRequestDTO request) {
        List<String> cancelled = new ArrayList<>();
        List<String> failed = new ArrayList<>();

        for (String bookingId : request.getBookingIds()) {
            try {
                cancelBooking(bookingId);
                cancelled.add(bookingId);
            } catch (Exception e) {
                log.warn("Failed to cancel booking {}: {}", bookingId, e.getMessage());
                failed.add(bookingId);
            }
        }
        return new BulkCancellationResponseDTO(cancelled, failed);
    }

    @Transactional
    public CancellationResponseDTO cancelBooking(String bookingId) {
        Booking booking = bookingRepository.findByBookingReference(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new InvalidBookingStateException("Booking already cancelled");
        }

        booking.getSeats().forEach(s -> s.setStatus(SeatStatus.AVAILABLE));
        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        BigDecimal refund = paymentService.refund(booking.getId());

        return new CancellationResponseDTO(bookingId, "CANCELLED", refund);
    }

    public BookingResponseDTO getBooking(String bookingId) {
        Booking booking = bookingRepository.findByBookingReference(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));
        return BookingResponseDTO.from(booking, null);
    }
}
