package com.xyz.cinema.strategy;

import com.xyz.cinema.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DiscountStrategyTest {

    private ThirdTicketDiscountStrategy thirdTicketStrategy;
    private AfternoonShowDiscountStrategy afternoonStrategy;

    @BeforeEach
    void setUp() {
        thirdTicketStrategy = new ThirdTicketDiscountStrategy();
        afternoonStrategy = new AfternoonShowDiscountStrategy();
    }

    // ---------------------------------------------------------------
    // ThirdTicketDiscountStrategy
    // ---------------------------------------------------------------

    @Test
    void thirdTicket_notApplicable_whenFewerThanThreeSeats() {
        DiscountContext ctx = contextWithSeats(2, false);
        assertThat(thirdTicketStrategy.isApplicable(ctx, BigDecimal.valueOf(400))).isFalse();
    }

    @Test
    void thirdTicket_applicable_whenExactlyThreeSeats() {
        DiscountContext ctx = contextWithSeats(3, false);
        assertThat(thirdTicketStrategy.isApplicable(ctx, BigDecimal.valueOf(600))).isTrue();
    }

    @Test
    void thirdTicket_discountsOnlyThirdSeat() {
        // 3 seats each priced at ₹200 → base = ₹600
        // 3rd seat discount = 50% of ₹200 = ₹100
        // Expected final = ₹500
        DiscountContext ctx = contextWithSeats(3, false);
        BigDecimal base = BigDecimal.valueOf(600);

        DiscountResult result = thirdTicketStrategy.apply(ctx, base);

        assertThat(result.getDiscountedAmount()).isEqualByComparingTo("500.00");
        assertThat(result.getDiscountValue()).isEqualByComparingTo("100.00");
        assertThat(result.getDescription()).contains("50%");
    }

    @Test
    void thirdTicket_moreThanThreeSeats_stillDiscountsOnlyThird() {
        // 5 seats at ₹200 each → base = ₹1000
        // Only 3rd seat (₹200) gets 50% off → discount = ₹100
        DiscountContext ctx = contextWithSeats(5, false);

        DiscountResult result = thirdTicketStrategy.apply(ctx, BigDecimal.valueOf(1000));

        assertThat(result.getDiscountedAmount()).isEqualByComparingTo("900.00");
    }

    // ---------------------------------------------------------------
    // AfternoonShowDiscountStrategy
    // ---------------------------------------------------------------

    @ParameterizedTest(name = "Time {0} should be afternoon: {1}")
    @CsvSource({
        "12:00, true",
        "14:30, true",
        "16:59, true",
        "11:59, false",
        "17:00, false",
        "20:00, false",
        "09:00, false"
    })
    void afternoonDiscount_applicability(String timeStr, boolean expected) {
        LocalTime time = LocalTime.parse(timeStr);
        DiscountContext ctx = contextWithTime(time);
        assertThat(afternoonStrategy.isApplicable(ctx, BigDecimal.valueOf(500))).isEqualTo(expected);
    }

    @Test
    void afternoonDiscount_applies20PercentOnCurrentAmount() {
        // If current amount after other discounts is ₹500 → 20% off = ₹100 → final ₹400
        DiscountContext ctx = contextWithTime(LocalTime.of(14, 0));

        DiscountResult result = afternoonStrategy.apply(ctx, BigDecimal.valueOf(500));

        assertThat(result.getDiscountedAmount()).isEqualByComparingTo("400.00");
        assertThat(result.getDiscountValue()).isEqualByComparingTo("100.00");
        assertThat(result.getDescription()).contains("20%");
    }

    // ---------------------------------------------------------------
    // Combined discount: 3rd ticket + afternoon show
    // ---------------------------------------------------------------

    @Test
    void combinedDiscounts_thirdTicketThenAfternoon() {
        // 3 seats at ₹200 each → base = ₹600
        // After 3rd ticket 50% off (₹100 off): ₹500
        // After afternoon 20% off (₹100 off): ₹400
        DiscountContext ctx = contextWithSeatsAndTime(3, LocalTime.of(14, 0));
        BigDecimal base = BigDecimal.valueOf(600);

        DiscountResult r1 = thirdTicketStrategy.apply(ctx, base);
        DiscountResult r2 = afternoonStrategy.apply(ctx, r1.getDiscountedAmount());

        assertThat(r2.getDiscountedAmount()).isEqualByComparingTo("400.00");
    }

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------

    private DiscountContext contextWithSeats(int count, boolean afternoon) {
        List<Seat> seats = buildSeats(count, 200);
        return DiscountContext.builder()
                .seats(seats)
                .isAfternoonShow(afternoon)
                .showTime(afternoon ? LocalTime.of(14, 0) : LocalTime.of(10, 0))
                .build();
    }

    private DiscountContext contextWithTime(LocalTime time) {
        boolean isAfternoon = !time.isBefore(LocalTime.of(12, 0)) && !time.isAfter(LocalTime.of(16, 59));
        return DiscountContext.builder()
                .seats(buildSeats(1, 200))
                .showTime(time)
                .isAfternoonShow(isAfternoon)
                .build();
    }

    private DiscountContext contextWithSeatsAndTime(int count, LocalTime time) {
        boolean isAfternoon = !time.isBefore(LocalTime.of(12, 0)) && !time.isAfter(LocalTime.of(16, 59));
        return DiscountContext.builder()
                .seats(buildSeats(count, 200))
                .showTime(time)
                .isAfternoonShow(isAfternoon)
                .build();
    }

    private List<Seat> buildSeats(int count, int priceEach) {
        List<Seat> seats = new java.util.ArrayList<>();
        for (int i = 0; i < count; i++) {
            seats.add(Seat.builder()
                    .seatNumber("R" + (i + 1))
                    .price(BigDecimal.valueOf(priceEach))
                    .status(SeatStatus.AVAILABLE)
                    .build());
        }
        return seats;
    }
}
