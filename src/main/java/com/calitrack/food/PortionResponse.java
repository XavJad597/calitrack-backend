package com.calitrack.food;

import java.math.BigDecimal;

/** A local unit such as "1 roti". amount is grams or ml, following the food's basis. */
public record PortionResponse(long id, String label, BigDecimal amount, boolean isDefault) {
}
