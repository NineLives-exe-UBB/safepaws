package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.model.PaymentMethod;
import com.ninelives.safepaws.model.TagColor;
import com.ninelives.safepaws.model.TagOrder;
import com.ninelives.safepaws.model.TagShape;

import java.math.BigDecimal;

/**
 * A placed SafePaws Tag order. Prices are in lei. Never contains card details.
 */
public record TagOrderResponse(
        String orderNumber,
        String petName,
        TagShape shape,
        TagColor color,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal subtotal,
        BigDecimal shipping,
        BigDecimal codFee,
        BigDecimal total,
        PaymentMethod paymentMethod,
        String estimatedDelivery
) {
    public static final String ESTIMATED_DELIVERY = "3–5 working days";

    public static TagOrderResponse from(TagOrder order) {
        return new TagOrderResponse(order.getOrderNumber(), order.getPetName(), order.getShape(), order.getColor(),
                order.getQuantity(), order.getUnitPrice(), order.getSubtotal(), order.getShipping(),
                order.getCodFee(), order.getTotal(), order.getPaymentMethod(), ESTIMATED_DELIVERY);
    }
}
