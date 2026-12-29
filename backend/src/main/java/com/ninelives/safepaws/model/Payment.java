package com.ninelives.safepaws.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A demo card payment: either for a boost (announcement set) or for a SafePaws Tag order (tag order set),
 * never both. Only the last 4 digits of the card are kept.
 */
@Entity
@Table(name = "payment")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "announcement_id")
    private Announcement announcement;

    /**
     * Set for a tag order payment; a payment is for a boost or a tag order, never both (V10).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tag_order_id")
    private TagOrder tagOrder;

    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "card_last4", nullable = false, length = 4)
    private String cardLast4;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Payment() {
    }

    /**
     * A card payment for boosting an announcement.
     */
    public Payment(User user, Announcement announcement, BigDecimal amount, String cardLast4) {
        this.user = user;
        this.announcement = announcement;
        this.amount = amount;
        this.cardLast4 = cardLast4;
    }

    /**
     * A card payment for a SafePaws Tag order.
     */
    public Payment(User user, TagOrder tagOrder, BigDecimal amount, String cardLast4) {
        this.user = user;
        this.tagOrder = tagOrder;
        this.amount = amount;
        this.cardLast4 = cardLast4;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Announcement getAnnouncement() {
        return announcement;
    }

    public TagOrder getTagOrder() {
        return tagOrder;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCardLast4() {
        return cardLast4;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
