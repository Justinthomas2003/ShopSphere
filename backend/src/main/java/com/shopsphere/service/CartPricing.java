package com.shopsphere.service;

import java.math.BigDecimal;

public final class CartPricing {
    private static final BigDecimal FREE_DELIVERY_THRESHOLD = BigDecimal.valueOf(1000);
    private static final BigDecimal DELIVERY_FEE = BigDecimal.valueOf(99);

    private CartPricing() {}

    public static BigDecimal delivery(BigDecimal subtotal) {
        if (subtotal.signum() <= 0 || subtotal.compareTo(FREE_DELIVERY_THRESHOLD) >= 0) {
            return BigDecimal.ZERO;
        }
        return DELIVERY_FEE;
    }

    public static BigDecimal total(BigDecimal subtotal) {
        return subtotal.add(delivery(subtotal));
    }
}
