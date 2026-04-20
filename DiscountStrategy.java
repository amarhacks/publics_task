package com.xyz.cinema.strategy;

import com.xyz.cinema.model.DiscountContext;
import com.xyz.cinema.model.DiscountResult;

import java.math.BigDecimal;

/**
 * Strategy Pattern for discount rules.
 * Each rule is isolated and can be independently tested and toggled.
 */
public interface DiscountStrategy {
    boolean isApplicable(DiscountContext context, BigDecimal currentAmount);
    DiscountResult apply(DiscountContext context, BigDecimal currentAmount);
    int getOrder(); // lower = higher priority
}
