package com.ninelives.safepaws.service;

import com.ninelives.safepaws.dto.CardDetails;
import com.ninelives.safepaws.dto.TagOrderRequest;
import com.ninelives.safepaws.dto.TagOrderResponse;
import com.ninelives.safepaws.exception.InvalidRequestException;
import com.ninelives.safepaws.exception.PaymentException;
import com.ninelives.safepaws.model.Payment;
import com.ninelives.safepaws.model.PaymentMethod;
import com.ninelives.safepaws.model.TagColor;
import com.ninelives.safepaws.model.TagOrder;
import com.ninelives.safepaws.model.TagShape;
import com.ninelives.safepaws.model.User;
import com.ninelives.safepaws.repository.PaymentRepository;
import com.ninelives.safepaws.repository.TagOrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static com.ninelives.safepaws.support.TestEntities.withId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Prices, payment and the confirmation email, with the payment and email services mocked.
 */
@ExtendWith(MockitoExtension.class)
class TagOrderServiceTest {

    private static final CardDetails CARD = new CardDetails("4242424242424242", "SafePaws Demo", 12, 2030, "123");

    @Mock
    private TagOrderRepository tagOrderRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private DemoPaymentService demoPaymentService;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private TagOrderService tagOrderService;

    private static TagOrderRequest order(TagShape shape, TagColor color, int quantity, PaymentMethod method,
                                         CardDetails card, String email) {
        return new TagOrderRequest("Mira", shape, color, quantity, "Ana Pop", email, "0712345678",
                "Str. Lalelelor 5", "Cluj-Napoca", "cluj", "400001", method, card);
    }

    private void loggedInAndSaving() {
        User ana = new User("ana@safepaws.dev", "hash", "Ana Pop");
        withId(ana, 1L);
        when(currentUserService.currentUser()).thenReturn(ana);
        when(tagOrderRepository.saveAndFlush(any())).thenAnswer(call -> {
            TagOrder saved = call.getArgument(0);
            withId(saved, 7L);
            ReflectionTestUtils.setField(saved, "orderNumber", "SP-2026-0001");
            return saved;
        });
    }

    private TagOrder savedOrder() {
        ArgumentCaptor<TagOrder> captor = ArgumentCaptor.forClass(TagOrder.class);
        verify(tagOrderRepository).saveAndFlush(captor.capture());
        return captor.getValue();
    }

    @ParameterizedTest(name = "{0} + {1} = {2} lei")
    @CsvSource({
            "ROUND, SILVER, 29", "ROUND, PINK, 33", "ROUND, TURQUOISE, 33", "ROUND, GOLD, 37",
            "BONE, SILVER, 34", "BONE, PINK, 38", "BONE, TURQUOISE, 38", "BONE, GOLD, 42",
            "HEART, SILVER, 34", "HEART, PINK, 38", "HEART, TURQUOISE, 38", "HEART, GOLD, 42"})
    void everyShapeAndColorHasItsPrice(TagShape shape, TagColor color, int expected) {
        assertThat(TagOrderService.unitPrice(shape, color)).isEqualByComparingTo(BigDecimal.valueOf(expected));
    }

    @Test
    void cashOnDeliveryAddsTheFeeAndChargesNothing() {
        loggedInAndSaving();

        TagOrderResponse response = tagOrderService.place(
                order(TagShape.HEART, TagColor.GOLD, 2, PaymentMethod.CASH_ON_DELIVERY, null, null));

        assertThat(response.unitPrice()).isEqualByComparingTo("42");
        assertThat(response.subtotal()).isEqualByComparingTo("84");
        assertThat(response.shipping()).isEqualByComparingTo("15");
        assertThat(response.codFee()).isEqualByComparingTo("5");
        assertThat(response.total()).isEqualByComparingTo("104");
        assertThat(response.paymentMethod()).isEqualTo(PaymentMethod.CASH_ON_DELIVERY);
        assertThat(response.orderNumber()).isEqualTo("SP-2026-0001");
        assertThat(response.estimatedDelivery()).isEqualTo("3–5 working days");
        verify(demoPaymentService, never()).charge(any(), any());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void aCardOrderIsChargedTheTotalAndSavesThePayment() {
        loggedInAndSaving();
        when(demoPaymentService.charge(eq(CARD), any())).thenReturn("4242");

        TagOrderResponse response = tagOrderService.place(
                order(TagShape.ROUND, TagColor.SILVER, 3, PaymentMethod.CARD, CARD, null));

        // 29 x 3 + 15 shipping, no cash on delivery fee
        assertThat(response.codFee()).isEqualByComparingTo("0");
        assertThat(response.total()).isEqualByComparingTo("102");
        ArgumentCaptor<BigDecimal> charged = ArgumentCaptor.forClass(BigDecimal.class);
        verify(demoPaymentService).charge(eq(CARD), charged.capture());
        assertThat(charged.getValue()).isEqualByComparingTo("102");

        ArgumentCaptor<Payment> payment = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(payment.capture());
        assertThat(payment.getValue().getTagOrder().getId()).isEqualTo(7L);
        assertThat(payment.getValue().getAnnouncement()).isNull();
        assertThat(payment.getValue().getAmount()).isEqualByComparingTo("102");
        assertThat(payment.getValue().getCardLast4()).isEqualTo("4242");
    }

    @Test
    void theOrderIsSavedWithTheServerPricesAndTheOfficialCounty() {
        loggedInAndSaving();

        tagOrderService.place(order(TagShape.BONE, TagColor.PINK, 1, PaymentMethod.CASH_ON_DELIVERY, null, null));

        TagOrder saved = savedOrder();
        assertThat(saved.getUnitPrice()).isEqualByComparingTo("38");
        assertThat(saved.getSubtotal()).isEqualByComparingTo("38");
        assertThat(saved.getTotal()).isEqualByComparingTo("58");
        assertThat(saved.getCounty()).isEqualTo("Cluj");
        assertThat(saved.getUser().getId()).isEqualTo(1L);
        assertThat(saved.getStatus().name()).isEqualTo("PLACED");
    }

    @Test
    void aCardOrderWithoutCardDetailsIs400AndNothingHappens() {
        User ana = new User("ana@safepaws.dev", "hash", "Ana Pop");
        when(currentUserService.currentUser()).thenReturn(ana);

        assertThatThrownBy(() -> tagOrderService.place(
                order(TagShape.ROUND, TagColor.SILVER, 1, PaymentMethod.CARD, null, null)))
                .isInstanceOfSatisfying(InvalidRequestException.class, ex -> assertThat(ex.getFieldErrors())
                        .singleElement()
                        .satisfies(error -> {
                            assertThat(error.field()).isEqualTo("card");
                            assertThat(error.message()).isEqualTo("Card details are required for a card payment");
                        }));
        verify(demoPaymentService, never()).charge(any(), any());
        verify(tagOrderRepository, never()).saveAndFlush(any());
    }

    @Test
    void aPaymentErrorIsReturnedUnchangedAndNothingIsSaved() {
        when(currentUserService.currentUser()).thenReturn(new User("a@b.ro", "hash", "Ana"));
        PaymentException declined = new PaymentException(HttpStatus.PAYMENT_REQUIRED, "The card was declined");
        when(demoPaymentService.charge(any(), any())).thenThrow(declined);

        assertThatThrownBy(() -> tagOrderService.place(
                order(TagShape.ROUND, TagColor.SILVER, 1, PaymentMethod.CARD, CARD, "ana@example.com")))
                .isSameAs(declined);
        verify(tagOrderRepository, never()).saveAndFlush(any());
        verify(emailService, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void noEmailIsSentWithoutAnEmail() {
        loggedInAndSaving();

        tagOrderService.place(order(TagShape.ROUND, TagColor.SILVER, 1, PaymentMethod.CASH_ON_DELIVERY, null, null));

        verify(emailService, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void theConfirmationIsSentToTheGivenEmailForCashOnDelivery() {
        loggedInAndSaving();

        tagOrderService.place(order(TagShape.HEART, TagColor.GOLD, 2, PaymentMethod.CASH_ON_DELIVERY, null,
                "ana@example.com"));

        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(emailService).send(eq("ana@example.com"),
                eq("Order SP-2026-0001 confirmed – Mira's SafePaws Tag"), body.capture());
        assertThat(body.getValue())
                .contains("Hi Ana Pop,")
                .contains("Thank you for your order! We've received it and we're already getting Mira's tag ready.")
                .contains("Heart &middot; Gold &middot; &quot;Mira&quot; &times; 2")
                .contains("Price per tag", "42 lei", "Subtotal", "84 lei", "Shipping", "15 lei")
                .contains("Cash on delivery fee", "5 lei", "Total", "104 lei")
                .contains("Cash on delivery: please have 104 lei ready for the courier")
                .contains("Delivering to: Str. Lalelelor 5, Cluj-Napoca, Cluj, 400001")
                .contains("Estimated delivery: 3–5 working days")
                .contains("When it arrives, attach it to Mira's collar. Anyone who scans it can reach you "
                        + "through SafePaws, without ever seeing your phone number.")
                .doesNotContain("Paid by card");
    }

    @Test
    void theCardConfirmationShowsTheLastFourDigitsAndNoCashOnDeliveryFee() {
        loggedInAndSaving();
        when(demoPaymentService.charge(any(), any())).thenReturn("4242");

        tagOrderService.place(order(TagShape.HEART, TagColor.GOLD, 2, PaymentMethod.CARD, CARD, "ana@example.com"));

        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(emailService).send(eq("ana@example.com"), anyString(), body.capture());
        assertThat(body.getValue())
                .contains("Paid by card ending in 4242")
                .contains("99 lei")
                .doesNotContain("Cash on delivery")
                .doesNotContain("4242424242424242")
                .doesNotContain(">123<");
    }

    @Test
    void whatTheUserTypedIsHtmlEscapedInTheEmail() {
        loggedInAndSaving();
        TagOrderRequest request = new TagOrderRequest("<b>Mia</b>", TagShape.ROUND, TagColor.SILVER, 1,
                "Ana <script>", "ana@example.com", "0712345678", "Str. \"A\" & B", "Cluj<", "Cluj", "400001",
                PaymentMethod.CASH_ON_DELIVERY, null);

        tagOrderService.place(request);

        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(emailService).send(anyString(), anyString(), body.capture());
        assertThat(body.getValue())
                .doesNotContain("<script>", "<b>Mia</b>", "Cluj<,")
                .contains("Ana &lt;script&gt;", "&lt;b&gt;Mia&lt;/b&gt;", "Str. &quot;A&quot; &amp; B", "Cluj&lt;");
    }

    @Test
    void leiAreShownWithoutDecimalsUnlessThereAreBani() {
        assertThat(TagOrderService.lei(new BigDecimal("104.00"))).isEqualTo("104 lei");
        assertThat(TagOrderService.lei(new BigDecimal("29.5"))).isEqualTo("29.50 lei");
        assertThat(TagOrderService.lei(new BigDecimal("100"))).isEqualTo("100 lei");
    }
}
