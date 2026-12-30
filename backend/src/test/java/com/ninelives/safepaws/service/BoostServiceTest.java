package com.ninelives.safepaws.service;

import com.ninelives.safepaws.dto.AnnouncementResponse;
import com.ninelives.safepaws.dto.CardDetails;
import com.ninelives.safepaws.exception.AnnouncementNotFoundException;
import com.ninelives.safepaws.exception.ApiException;
import com.ninelives.safepaws.exception.PaymentException;
import com.ninelives.safepaws.model.Announcement;
import com.ninelives.safepaws.model.AnnouncementStatus;
import com.ninelives.safepaws.model.Payment;
import com.ninelives.safepaws.model.Species;
import com.ninelives.safepaws.repository.AnnouncementRepository;
import com.ninelives.safepaws.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static com.ninelives.safepaws.support.TestEntities.user;
import static com.ninelives.safepaws.support.TestEntities.withId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BoostServiceTest {

    private static final Long ID = 9L;
    private static final BigDecimal PRICE = new BigDecimal("9.99");
    private static final CardDetails CARD = new CardDetails("4242424242424242", "SafePaws Demo", 12, 2030, "123");

    @Mock
    private AnnouncementRepository announcementRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private DemoPaymentService demoPaymentService;

    @Mock
    private AnnouncementService announcementService;

    @Mock
    private EmailService emailService;

    @Spy
    private FrontendLinks frontendLinks = new FrontendLinks("http://localhost:4200");

    @InjectMocks
    private BoostService boostService;

    private static Announcement announcement() {
        Announcement announcement = withId(new Announcement(), ID);
        announcement.setOwner(user(5L, "owner@example.com", "Test Owner"));
        announcement.setStatus(AnnouncementStatus.ACTIVE);
        announcement.setSpecies(Species.CAT);
        announcement.setPetName("Mira");
        return announcement;
    }

    private void found(Announcement announcement) {
        when(announcementRepository.findById(ID)).thenReturn(Optional.of(announcement));
    }

    private void prepareSuccessfulPayment(Announcement announcement) {
        found(announcement);
        when(demoPaymentService.charge(CARD, PRICE)).thenReturn("4242");
    }

    @Test
    void successfullyBoostsAnnouncement() {
        Announcement announcement = announcement();
        prepareSuccessfulPayment(announcement);
        AnnouncementResponse response = mock(AnnouncementResponse.class);
        when(announcementService.findById(ID)).thenReturn(response);
        LocalDateTime before = LocalDateTime.now().plusDays(7).minusSeconds(1);

        AnnouncementResponse result = boostService.boost(ID, CARD, null);

        LocalDateTime after = LocalDateTime.now().plusDays(7).plusSeconds(1);
        assertThat(result).isSameAs(response);
        assertThat(announcement.getBoostedUntil()).isBetween(before, after);
        ArgumentCaptor<Payment> payment = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(payment.capture());
        assertThat(payment.getValue().getAmount()).isEqualByComparingTo("9.99");
        assertThat(payment.getValue().getCardLast4()).isEqualTo("4242");
        assertThat(payment.getValue().getUser()).isSameAs(announcement.getOwner());
        assertThat(payment.getValue().getAnnouncement()).isSameAs(announcement);
        verify(announcementRepository).save(announcement);
        verifyNoInteractions(emailService);
    }

    @Test
    void runningBoostCannotBeBoughtAgain() {
        Announcement announcement = announcement();
        announcement.setBoostedUntil(LocalDateTime.now().plusDays(3));
        found(announcement);

        assertThatThrownBy(() -> boostService.boost(ID, CARD, null))
                .isInstanceOfSatisfying(ApiException.class, exception -> {
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(exception.getMessage()).isEqualTo("This announcement is already boosted");
                });
        verifyNoInteractions(demoPaymentService, paymentRepository);
    }

    @Test
    void endedBoostCanBeBoughtAgain() {
        Announcement announcement = announcement();
        announcement.setBoostedUntil(LocalDateTime.now().minusDays(1));
        prepareSuccessfulPayment(announcement);

        boostService.boost(ID, CARD, null);

        assertThat(announcement.getBoostedUntil()).isAfter(LocalDateTime.now().plusDays(6));
        verify(demoPaymentService).charge(CARD, PRICE);
    }

    @Test
    void missingAnnouncementReturns404() {
        when(announcementRepository.findById(ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> boostService.boost(ID, CARD, null))
                .isInstanceOf(AnnouncementNotFoundException.class);
        verifyNoInteractions(demoPaymentService, paymentRepository);
    }

    @Test
    void onlyOwnerCanBoost() {
        Announcement announcement = announcement();
        found(announcement);
        doThrow(new ApiException(HttpStatus.FORBIDDEN, "You can only change your own announcements"))
                .when(currentUserService).requireOwner(announcement);

        assertThatThrownBy(() -> boostService.boost(ID, CARD, null))
                .isInstanceOfSatisfying(ApiException.class,
                        exception -> assertThat(exception.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        verifyNoInteractions(demoPaymentService, paymentRepository);
    }

    @Test
    void resolvedAnnouncementsCannotBeBoosted() {
        Announcement announcement = announcement();
        announcement.setStatus(AnnouncementStatus.RESOLVED);
        found(announcement);

        assertThatThrownBy(() -> boostService.boost(ID, CARD, null))
                .isInstanceOfSatisfying(ApiException.class,
                        exception -> assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        verifyNoInteractions(demoPaymentService, paymentRepository);
    }

    @Test
    void failedPaymentDoesNotBoostAnnouncement() {
        Announcement announcement = announcement();
        found(announcement);
        when(demoPaymentService.charge(CARD, PRICE))
                .thenThrow(new PaymentException(HttpStatus.PAYMENT_REQUIRED, "Insufficient funds"));

        assertThatThrownBy(() -> boostService.boost(ID, CARD, null))
                .isInstanceOfSatisfying(PaymentException.class,
                        exception -> assertThat(exception.getStatus()).isEqualTo(HttpStatus.PAYMENT_REQUIRED));
        assertThat(announcement.getBoostedUntil()).isNull();
        verifyNoInteractions(paymentRepository, emailService);
        verify(announcementRepository, never()).save(any());
    }

    @Test
    void sendsConfirmationEmailWhenProvided() {
        prepareSuccessfulPayment(announcement());

        boostService.boost(ID, CARD, " customer@example.com ");

        ArgumentCaptor<String> subject = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(emailService).send(eq("customer@example.com"), subject.capture(), body.capture());
        assertThat(subject.getValue()).contains("Your announcement is boosted until");
        assertThat(body.getValue())
                .contains("Test Owner", "Mira", "9.99 lei", "4242", "http://localhost:4200/announcements/9")
                .doesNotContain(CARD.cardNumber())
                .doesNotContain("CVC");
    }

    @Test
    void blankEmailDoesNotSendConfirmation() {
        prepareSuccessfulPayment(announcement());

        boostService.boost(ID, CARD, "   ");

        verifyNoInteractions(emailService);
    }

    @Test
    void failedPaymentRecordPreventsBoostUpdate() {
        Announcement announcement = announcement();
        prepareSuccessfulPayment(announcement);
        when(paymentRepository.save(any(Payment.class))).thenThrow(new IllegalStateException("Database error"));

        assertThatThrownBy(() -> boostService.boost(ID, CARD, null)).isInstanceOf(IllegalStateException.class);
        assertThat(announcement.getBoostedUntil()).isNull();
        verify(announcementRepository, never()).save(any());
    }
}
