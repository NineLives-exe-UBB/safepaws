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
import com.ninelives.safepaws.model.User;
import com.ninelives.safepaws.repository.AnnouncementRepository;
import com.ninelives.safepaws.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BoostServiceTest {

    private static final Long ID = 9L;
    private static final BigDecimal PRICE = new BigDecimal("9.99");

    private static final CardDetails CARD = new CardDetails(
            "4242424242424242", "SafePaws Demo", 12, 2030, "123"
    );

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

    @InjectMocks
    private BoostService boostService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                boostService, "frontendUrl", "http://localhost:4200"
        );
    }

    private Announcement announcement() {
        User owner = new User(
                "owner@example.com", "hash", "Test Owner"
        );
        ReflectionTestUtils.setField(owner, "id", 5L);

        Announcement announcement = new Announcement();
        ReflectionTestUtils.setField(announcement, "id", ID);
        announcement.setOwner(owner);
        announcement.setStatus(AnnouncementStatus.ACTIVE);
        announcement.setSpecies(Species.CAT);
        announcement.setPetName("Mira");

        return announcement;
    }

    private void prepareSuccessfulPayment(Announcement announcement) {
        when(announcementRepository.findById(ID))
                .thenReturn(Optional.of(announcement));

        when(currentUserService.currentUser())
                .thenReturn(announcement.getOwner());

        when(demoPaymentService.charge(CARD, PRICE))
                .thenReturn("4242");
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
        assertThat(announcement.getBoostedUntil())
                .isBetween(before, after);

        ArgumentCaptor<Payment> captor =
                ArgumentCaptor.forClass(Payment.class);

        verify(paymentRepository).save(captor.capture());

        Payment payment = captor.getValue();

        assertThat(payment.getAmount()).isEqualByComparingTo("9.99");
        assertThat(payment.getCardLast4()).isEqualTo("4242");
        assertThat(payment.getUser()).isSameAs(announcement.getOwner());
        assertThat(payment.getAnnouncement()).isSameAs(announcement);

        verify(announcementRepository).save(announcement);
        verifyNoInteractions(emailService);
    }

    @Test
    void boostingAgainResetsSevenDaysFromNow() {
        Announcement announcement = announcement();

        LocalDateTime oldExpiration = LocalDateTime.now().plusDays(20);
        announcement.setBoostedUntil(oldExpiration);

        prepareSuccessfulPayment(announcement);

        boostService.boost(ID, CARD, null);

        assertThat(announcement.getBoostedUntil())
                .isBefore(oldExpiration)
                .isAfter(LocalDateTime.now().plusDays(6));

        verify(demoPaymentService).charge(CARD, PRICE);
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    void missingAnnouncementReturns404() {
        when(announcementRepository.findById(ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> boostService.boost(ID, CARD, null))
                .isInstanceOf(AnnouncementNotFoundException.class);

        verifyNoInteractions(demoPaymentService, paymentRepository);
    }

    @Test
    void onlyOwnerCanBoost() {
        Announcement announcement = announcement();

        when(announcementRepository.findById(ID))
                .thenReturn(Optional.of(announcement));

        doThrow(new ApiException(
                HttpStatus.FORBIDDEN,
                "You can only change your own announcements"
        )).when(currentUserService).requireOwner(announcement);

        assertThatThrownBy(() -> boostService.boost(ID, CARD, null))
                .isInstanceOfSatisfying(
                        ApiException.class,
                        ex -> assertThat(ex.getStatus())
                                .isEqualTo(HttpStatus.FORBIDDEN)
                );

        verifyNoInteractions(demoPaymentService, paymentRepository);
    }

    @Test
    void resolvedAnnouncementsCannotBeBoosted() {
        Announcement announcement = announcement();
        announcement.setStatus(AnnouncementStatus.RESOLVED);

        when(announcementRepository.findById(ID))
                .thenReturn(Optional.of(announcement));

        assertThatThrownBy(() -> boostService.boost(ID, CARD, null))
                .isInstanceOfSatisfying(
                        ApiException.class,
                        ex -> assertThat(ex.getStatus())
                                .isEqualTo(HttpStatus.BAD_REQUEST)
                );

        verifyNoInteractions(demoPaymentService, paymentRepository);
    }

    @Test
    void failedPaymentDoesNotBoostAnnouncement() {
        Announcement announcement = announcement();

        when(announcementRepository.findById(ID))
                .thenReturn(Optional.of(announcement));

        when(currentUserService.currentUser())
                .thenReturn(announcement.getOwner());

        when(demoPaymentService.charge(CARD, PRICE))
                .thenThrow(new PaymentException(
                        HttpStatus.PAYMENT_REQUIRED,
                        "Insufficient funds"
                ));

        assertThatThrownBy(() -> boostService.boost(ID, CARD, null))
                .isInstanceOfSatisfying(
                        PaymentException.class,
                        ex -> assertThat(ex.getStatus())
                                .isEqualTo(HttpStatus.PAYMENT_REQUIRED)
                );

        assertThat(announcement.getBoostedUntil()).isNull();

        verifyNoInteractions(paymentRepository, emailService);
        verify(announcementRepository, never()).save(any());
    }

    @Test
    void sendsConfirmationEmailWhenProvided() {
        Announcement announcement = announcement();
        prepareSuccessfulPayment(announcement);

        boostService.boost(ID, CARD, " customer@example.com ");

        ArgumentCaptor<String> subject =
                ArgumentCaptor.forClass(String.class);

        ArgumentCaptor<String> body =
                ArgumentCaptor.forClass(String.class);

        verify(emailService).send(
                eq("customer@example.com"),
                subject.capture(),
                body.capture()
        );

        assertThat(subject.getValue())
                .contains("Your announcement is boosted until");

        assertThat(body.getValue())
                .contains("Test Owner")
                .contains("Mira")
                .contains("9.99 lei")
                .contains("4242")
                .contains("http://localhost:4200/announcements/9");

        assertThat(body.getValue())
                .doesNotContain(CARD.cardNumber())
                .doesNotContain("CVC");
    }

    @Test
    void blankEmailDoesNotSendConfirmation() {
        Announcement announcement = announcement();
        prepareSuccessfulPayment(announcement);

        boostService.boost(ID, CARD, "   ");

        verifyNoInteractions(emailService);
    }

    @Test
    void failedPaymentRecordPreventsBoostUpdate() {
        Announcement announcement = announcement();
        prepareSuccessfulPayment(announcement);

        when(paymentRepository.save(any(Payment.class)))
                .thenThrow(new IllegalStateException("Database error"));

        assertThatThrownBy(() -> boostService.boost(ID, CARD, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(announcement.getBoostedUntil()).isNull();
        verify(announcementRepository, never()).save(any());
    }
}
