package com.ninelives.safepaws.model;

import java.math.BigDecimal;

/**
 * The color of a SafePaws Tag and what it adds to the base price, in lei.
 */
public enum TagColor {
    SILVER("Silver", "0"),
    PINK("Pink", "4"),
    TURQUOISE("Turquoise", "4"),
    GOLD("Gold", "8");

    private final String label;
    private final BigDecimal extraPrice;

    TagColor(String label, String extraPrice) {
        this.label = label;
        this.extraPrice = new BigDecimal(extraPrice);
    }

    public String getLabel() {
        return label;
    }

    public BigDecimal getExtraPrice() {
        return extraPrice;
    }
}
