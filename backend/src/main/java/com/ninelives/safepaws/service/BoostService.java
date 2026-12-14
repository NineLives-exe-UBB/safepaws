package com.ninelives.safepaws.service;

import com.ninelives.safepaws.dto.AnnouncementResponse;
import com.ninelives.safepaws.dto.CardDetails;
import com.ninelives.safepaws.exception.AnnouncementNotFoundException;
import com.ninelives.safepaws.model.Announcement;
import com.ninelives.safepaws.model.AnnouncementStatus;
import com.ninelives.safepaws.model.Payment;
import com.ninelives.safepaws.model.User;
import com.ninelives.safepaws.repository.AnnouncementRepository;
import com.ninelives.safepaws.repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
public class BoostService {

    private static final BigDecimal BOOST_PRICE = new BigDecimal("9.99");

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH);

    private final AnnouncementRepository announcementRepository;
    private final PaymentRepository paymentRepository;
    private final CurrentUserService currentUserService;
    private final DemoPaymentService demoPaymentService;
    private final AnnouncementService announcementService;
    private final EmailService emailService;

    @Value("${app.frontend.base-url}")
    private String frontendUrl;

    public BoostService(
            AnnouncementRepository announcementRepository,
            PaymentRepository paymentRepository,
            CurrentUserService currentUserService,
            DemoPaymentService demoPaymentService,
            AnnouncementService announcementService,
            EmailService emailService) {

        this.announcementRepository = announcementRepository;
        this.paymentRepository = paymentRepository;
        this.currentUserService = currentUserService;
        this.demoPaymentService = demoPaymentService;
        this.announcementService = announcementService;
        this.emailService = emailService;
    }

    @Transactional
    public AnnouncementResponse boost(Long announcementId, CardDetails card, String email) {

        Announcement announcement = announcementRepository.findById(announcementId)
                .orElseThrow(() -> new AnnouncementNotFoundException(announcementId));

        // Only the owner can boost this announcement
        currentUserService.requireOwner(announcement);

        // Only ACTIVE announcements can be boosted
        if (announcement.getStatus() != AnnouncementStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only active announcements can be boosted"
            );
        }

        User owner = currentUserService.currentUser();

        // Charge the demo card
        String last4 = demoPaymentService.charge(card, BOOST_PRICE);

        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        LocalDateTime boostedUntil = now.plusDays(7);

        // Save the payment history
        paymentRepository.save(
                new Payment(owner, announcement, BOOST_PRICE, last4)
        );

        // Start a new seven-day boost, even if already boosted
        announcement.setBoostedUntil(boostedUntil);
        announcementRepository.save(announcement);

        // Confirmation email is optional
        if (email != null && !email.isBlank()) {
            String subject = "Your announcement is boosted until "
                    + boostedUntil.format(DATE_FORMAT);

            emailService.send(
                    email.trim(),
                    subject,
                    confirmationHtml(owner, announcement, now, boostedUntil, last4)
            );
        }

        return announcementService.findById(announcementId);
    }

    private String confirmationHtml(
            User owner,
            Announcement announcement,
            LocalDateTime paidAt,
            LocalDateTime boostedUntil,
            String last4) {

        String petName = announcement.getPetName() != null
                ? announcement.getPetName()
                : announcement.getSpecies().name().toLowerCase(Locale.ENGLISH);

        String link = frontendUrl.replaceAll("/+$", "")
                + "/announcements/" + announcement.getId();

        return """
                <p>Hi %s,</p>
                <p>Thank you for boosting <strong>%s</strong>!</p>
                <p>For the next 7 days, until <strong>%s</strong>,
                your announcement will be shown first in the list,
                so more neighbours will see it.</p>
                <p>Payment: 9.99 lei &middot; card ending in %s
                &middot; %s</p>
                <p>We hope your pet is back home very soon.
                Sharing the announcement with friends and neighbours helps too.</p>
                <p><a href="%s">View your announcement</a></p>
                """.formatted(
                escapeHtml(owner.getDisplayName()),
                escapeHtml(petName),
                boostedUntil.format(DATE_FORMAT),
                last4,
                paidAt.format(TIME_FORMAT),
                escapeHtml(link)
        );
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
