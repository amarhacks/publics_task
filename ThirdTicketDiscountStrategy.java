package com.xyz.cinema.strategy;

import com.xyz.cinema.model.DiscountContext;
import com.xyz.cinema.model.DiscountResult;
import com.xyz.cinema.model.Seat;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Rule: The 3rd ticket in a single booking gets a 50% discount.
 *
 * If the booking has 3 or more seats, the seat at index 2 (3rd seat)
 * gets 50% off its base price.
 */
@Component
@Order(1)
public class ThirdTicketDiscountStrategy implements DiscountStrategy {

    private static final int THIRD_TICKET_INDEX = 2; // 0-based
    private static final BigDecimal DISCOUNT_RATE = new BigDecimal("0.50");

    @Override
    public boolean isApplicable(DiscountContext context, BigDecimal currentAmount) {
        return context.getSeats().size() >= 3;
    }

    @Override
    public DiscountResult apply(DiscountContext context, BigDecimal currentAmount) {
        List<Seat> seats = context.getSeats();
        Seat thirdSeat = seats.get(THIRD_TICKET_INDEX);

        BigDecimal discountOnThirdSeat = thirdSeat.getPrice()
                .multiply(DISCOUNT_RATE)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal discountedTotal = currentAmount.subtract(discountOnThirdSeat);

        return DiscountResult.builder()
                .discountedAmount(discountedTotal)
                .discountValue(discountOnThirdSeat)
                .description(String.format("50%% off 3rd ticket (seat %s): -₹%.2f",
                        thirdSeat.getSeatNumber(), discountOnThirdSeat))
                .build();
    }

    @Override
    public int getOrder() { return 1; }
}
