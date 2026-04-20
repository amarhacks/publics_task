package com.xyz.cinema.strategy;

import com.xyz.cinema.model.DiscountContext;
import com.xyz.cinema.model.DiscountResult;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Rule: Tickets booked for the afternoon show (12:00 PM – 4:59 PM) get a 20% discount.
 *
 * This strategy is applied AFTER ThirdTicketDiscountStrategy so the 20% is applied
 * on the already-discounted subtotal (strategies are composable).
 */
@Component
@Order(2)
public class AfternoonShowDiscountStrategy implements DiscountStrategy {

    private static final BigDecimal DISCOUNT_RATE = new BigDecimal("0.20");

    @Override
    public boolean isApplicable(DiscountContext context, BigDecimal currentAmount) {
        return context.isAfternoonShow();
    }

    @Override
    public DiscountResult apply(DiscountContext context, BigDecimal currentAmount) {
        BigDecimal discountValue = currentAmount
                .multiply(DISCOUNT_RATE)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal discountedTotal = currentAmount.subtract(discountValue);

        return DiscountResult.builder()
                .discountedAmount(discountedTotal)
                .discountValue(discountValue)
                .description(String.format("20%% Afternoon Show discount (show at %s): -₹%.2f",
                        context.getShowTime(), discountValue))
                .build();
    }

    @Override
    public int getOrder() { return 2; }
}
