package com.ninelives.safepaws.service;

import com.ninelives.safepaws.dto.AnnouncementResponse;
import com.ninelives.safepaws.dto.CardDetails;
import com.ninelives.safepaws.exception.AnnouncementNotFoundException;
import com.ninelives.safepaws.exception.BadRequestException;
import com.ninelives.safepaws.model.Announcement;
import com.ninelives.safepaws.model.AnnouncementStatus;
import com.ninelives.safepaws.model.Payment;
import com.ninelives.safepaws.model.User;
import com.ninelives.safepaws.repository.AnnouncementRepository;
import com.ninelives.safepaws.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * Boosting an announcement: the owner pays with a demo card and the announcement is shown first in
 * the list for 7 days. A new boost can be bought only once the last one has ended. The confirmation
 * email is optional.
 */
@Service
public class BoostService {

    static final BigDecimal BOOST_PRICE = new BigDecimal("9.99");
    static final int BOOST_DAYS = 7;

    private static final DateTimeFormatter DAY_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH);

    private final AnnouncementRepository announcementRepository;
    private final PaymentRepository paymentRepository;
    private final CurrentUserService currentUserService;
    private final DemoPaymentService demoPaymentService;
    private final AnnouncementService announcementService;
    private final EmailService emailService;
    private final FrontendLinks frontendLinks;

    public BoostService(AnnouncementRepository announcementRepository,
                        PaymentRepository paymentRepository,
                        CurrentUserService currentUserService,
                        DemoPaymentService demoPaymentService,
                        AnnouncementService announcementService,
                        EmailService emailService,
                        FrontendLinks frontendLinks) {
        this.announcementRepository = announcementRepository;
        this.paymentRepository = paymentRepository;
        this.currentUserService = currentUserService;
        this.demoPaymentService = demoPaymentService;
        this.announcementService = announcementService;
        this.emailService = emailService;
        this.frontendLinks = frontendLinks;
    }

    /**
     * Charges the card, saves the payment and sets the end of the boost in one transaction, so if
     * anything fails nothing is kept. The email is sent only after the transaction commits.
     */
    @Transactional
    public AnnouncementResponse boost(Long announcementId, CardDetails card, String email) {
        Announcement announcement = announcementRepository.findById(announcementId)
                .orElseThrow(() -> new AnnouncementNotFoundException(announcementId));
        currentUserService.requireOwner(announcement);
        if (announcement.getStatus() != AnnouncementStatus.ACTIVE) {
            throw new BadRequestException("Only active announcements can be boosted");
        }
        if (announcement.isBoostedAt(LocalDateTime.now())) {
            throw new BadRequestException("This announcement is already boosted");
        }

        // after requireOwner, the owner is the logged-in user
        User owner = announcement.getOwner();
        String cardLast4 = demoPaymentService.charge(card, BOOST_PRICE);
        paymentRepository.save(new Payment(owner, announcement, BOOST_PRICE, cardLast4));

        LocalDateTime paidAt = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        announcement.setBoostedUntil(paidAt.plusDays(BOOST_DAYS));
        announcementRepository.save(announcement);

        if (email != null && !email.isBlank()) {
            emailService.send(email.strip(), subject(announcement),
                    confirmationHtml(announcement, paidAt, cardLast4));
        }

        return announcementService.findById(announcementId);
    }

    private static String subject(Announcement announcement) {
        return "Your announcement is boosted until " + announcement.getBoostedUntil().format(DAY_FORMAT);
    }

    /**
     * Everything a user typed (their name, the pet's name) is HTML-escaped.
     */
    private String confirmationHtml(Announcement announcement, LocalDateTime paidAt, String cardLast4) {
        String petName = announcement.getPetName() != null
                ? announcement.getPetName()
                : announcement.getSpecies().name().toLowerCase(Locale.ENGLISH);

        return """
                <p>Hi %s,</p>
                <p>Thank you for boosting <strong>%s</strong>!</p>
                <p>For the next %d days, until <strong>%s</strong>, your announcement will be shown first
                in the list, so more neighbours will see it.</p>
                <p>Payment: %s lei &middot; card ending in %s &middot; %s</p>
                <p>We hope your pet is back home very soon. Sharing the announcement with friends and
                neighbours helps too.</p>
                <p><a href="%s">View your announcement</a></p>
                """.formatted(
                HtmlUtils.htmlEscape(announcement.getOwner().getDisplayName()),
                HtmlUtils.htmlEscape(petName),
                BOOST_DAYS,
                announcement.getBoostedUntil().format(DAY_FORMAT),
                BOOST_PRICE.toPlainString(),
                cardLast4,
                paidAt.format(DATE_TIME_FORMAT),
                HtmlUtils.htmlEscape(frontendLinks.announcement(announcement.getId())));
    }
}
