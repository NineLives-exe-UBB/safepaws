package com.ninelives.safepaws.model;

import java.math.BigDecimal;

/**
 * The shape of a SafePaws Tag and what it adds to the base price, in lei.
 */
public enum TagShape {
    ROUND("Round", "0"),
    BONE("Bone", "5"),
    HEART("Heart", "5");

    private final String label;
    private final BigDecimal extraPrice;

    TagShape(String label, String extraPrice) {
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
