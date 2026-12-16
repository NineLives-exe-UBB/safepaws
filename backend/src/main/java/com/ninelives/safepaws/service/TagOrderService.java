package com.ninelives.safepaws.service;

import com.ninelives.safepaws.dto.TagOrderRequest;
import com.ninelives.safepaws.dto.TagOrderResponse;
import com.ninelives.safepaws.exception.InvalidRequestException;
import com.ninelives.safepaws.model.Payment;
import com.ninelives.safepaws.model.PaymentMethod;
import com.ninelives.safepaws.model.RomanianCounties;
import com.ninelives.safepaws.model.TagColor;
import com.ninelives.safepaws.model.TagOrder;
import com.ninelives.safepaws.model.TagShape;
import com.ninelives.safepaws.model.User;
import com.ninelives.safepaws.repository.PaymentRepository;
import com.ninelives.safepaws.repository.TagOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.math.BigDecimal;

/**
 * SafePaws Tag orders. Prices are always calculated here, never taken from the request.
 */
@Service
public class TagOrderService {

    /**
     * Per tag: the pet's name, the round shape and the silver color are included.
     */
    static final BigDecimal BASE_PRICE = new BigDecimal("29.00");
    static final BigDecimal SHIPPING = new BigDecimal("15.00");
    static final BigDecimal CASH_ON_DELIVERY_FEE = new BigDecimal("5.00");

    private final TagOrderRepository tagOrderRepository;
    private final PaymentRepository paymentRepository;
    private final CurrentUserService currentUserService;
    private final DemoPaymentService demoPaymentService;
    private final EmailService emailService;

    public TagOrderService(TagOrderRepository tagOrderRepository,
                           PaymentRepository paymentRepository,
                           CurrentUserService currentUserService,
                           DemoPaymentService demoPaymentService,
                           EmailService emailService) {
        this.tagOrderRepository = tagOrderRepository;
        this.paymentRepository = paymentRepository;
        this.currentUserService = currentUserService;
        this.demoPaymentService = demoPaymentService;
        this.emailService = emailService;
    }

    /**
     * Calculates the prices, charges a card order (errors of the payment service are returned unchanged),
     * saves the order and, when an email is given, sends the confirmation after the order is saved.
     */
    @Transactional
    public TagOrderResponse place(TagOrderRequest request) {
        User user = currentUserService.currentUser();
        boolean byCard = request.paymentMethod() == PaymentMethod.CARD;
        if (byCard && request.card() == null) {
            throw new InvalidRequestException("card", "Card details are required for a card payment");
        }

        BigDecimal unitPrice = unitPrice(request.shape(), request.color());
        BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(request.quantity()));
        BigDecimal codFee = byCard ? BigDecimal.ZERO.setScale(2) : CASH_ON_DELIVERY_FEE;
        BigDecimal total = subtotal.add(SHIPPING).add(codFee);

        // charged first: if the card fails, nothing is saved
        String cardLast4 = byCard ? demoPaymentService.charge(request.card(), total) : null;

        TagOrder order = tagOrderRepository.saveAndFlush(new TagOrder(user, request.petName(), request.shape(),
                request.color(), request.quantity(), request.fullName(), request.email(), request.phone(),
                request.address(), request.city(), RomanianCounties.officialName(request.county()).orElseThrow(),
                request.postalCode(), request.paymentMethod(), unitPrice, subtotal, SHIPPING, codFee, total));

        if (byCard) {
            paymentRepository.save(new Payment(user, order, total, cardLast4));
        }
        if (order.getEmail() != null) {
            emailService.send(order.getEmail(), subject(order), confirmationHtml(order, cardLast4));
        }

        return TagOrderResponse.from(order);
    }

    /**
     * Base price plus what the shape and the color add.
     */
    static BigDecimal unitPrice(TagShape shape, TagColor color) {
        return BASE_PRICE.add(shape.getExtraPrice()).add(color.getExtraPrice());
    }

    static String subject(TagOrder order) {
        return "Order " + order.getOrderNumber() + " confirmed – " + order.getPetName() + "'s SafePaws Tag";
    }

    /**
     * Everything the user typed is HTML-escaped.
     */
    static String confirmationHtml(TagOrder order, String cardLast4) {
        String petName = escape(order.getPetName());
        String codFeeRow = order.getPaymentMethod() == PaymentMethod.CASH_ON_DELIVERY
                ? row("Cash on delivery fee", lei(order.getCodFee()))
                : "";
        String payment = order.getPaymentMethod() == PaymentMethod.CARD
                ? "Paid by card ending in " + escape(cardLast4)
                : "Cash on delivery: please have " + lei(order.getTotal()) + " ready for the courier";

        return """
                <p>Hi %s,</p>
                <p>Thank you for your order! We've received it and we're already getting %s's tag ready.</p>
                <p><strong>%s &middot; %s &middot; &quot;%s&quot; &times; %d</strong></p>
                <table role="presentation" cellspacing="0" cellpadding="4">
                %s%s%s%s%s</table>
                <p>%s</p>
                <p>Delivering to: %s, %s, %s, %s<br>Estimated delivery: %s</p>
                <p>When it arrives, attach it to %s's collar. Anyone who scans it can reach you through SafePaws, \
                without ever seeing your phone number.</p>
                """.formatted(
                escape(order.getFullName()),
                petName,
                order.getShape().getLabel(), order.getColor().getLabel(), petName, order.getQuantity(),
                row("Price per tag", lei(order.getUnitPrice())),
                row("Subtotal", lei(order.getSubtotal())),
                row("Shipping", lei(order.getShipping())),
                codFeeRow,
                row("<strong>Total</strong>", "<strong>" + lei(order.getTotal()) + "</strong>"),
                payment,
                escape(order.getAddress()), escape(order.getCity()), escape(order.getCounty()),
                escape(order.getPostalCode()),
                TagOrderResponse.ESTIMATED_DELIVERY,
                petName);
    }

    private static String row(String label, String value) {
        return "<tr><td>" + label + "</td><td align=\"right\">" + value + "</td></tr>\n";
    }

    /**
     * 104 lei, or 29.50 lei when there are bani.
     */
    static String lei(BigDecimal amount) {
        BigDecimal plain = amount.stripTrailingZeros();
        return (plain.scale() <= 0 ? plain.toPlainString() : amount.setScale(2).toPlainString()) + " lei";
    }

    private static String escape(String text) {
        return HtmlUtils.htmlEscape(text);
    }
}
