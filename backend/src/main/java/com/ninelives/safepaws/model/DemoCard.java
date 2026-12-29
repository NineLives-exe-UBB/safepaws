package com.ninelives.safepaws.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * A test card for the demo payments, seeded in V10. Its balance goes down with every payment.
 */
@Entity
@Table(name = "demo_card")
public class DemoCard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "card_number", nullable = false, length = 16, unique = true)
    private String cardNumber;

    @Column(name = "holder_name", nullable = false, length = 100)
    private String holderName;

    @Column(name = "exp_month", nullable = false)
    private int expMonth;

    @Column(name = "exp_year", nullable = false)
    private int expYear;

    @Column(name = "cvc", nullable = false, length = 3)
    private String cvc;

    @Column(name = "balance", nullable = false, precision = 10, scale = 2)
    private BigDecimal balance;

    @Column(name = "always_declined", nullable = false)
    private boolean alwaysDeclined;

    protected DemoCard() {
    }

    public DemoCard(String cardNumber, String holderName, int expMonth, int expYear, String cvc,
                    BigDecimal balance, boolean alwaysDeclined) {
        this.cardNumber = cardNumber;
        this.holderName = holderName;
        this.expMonth = expMonth;
        this.expYear = expYear;
        this.cvc = cvc;
        this.balance = balance;
        this.alwaysDeclined = alwaysDeclined;
    }

    public Long getId() {
        return id;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public String getHolderName() {
        return holderName;
    }

    public int getExpMonth() {
        return expMonth;
    }

    public int getExpYear() {
        return expYear;
    }

    public String getCvc() {
        return cvc;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public boolean isAlwaysDeclined() {
        return alwaysDeclined;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }
}
