package com.ninelives.safepaws.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A SafePaws Tag order (table from V10). The prices are calculated by the backend and saved as they
 * were when ordering.
 */
@Entity
@Table(name = "tag_order")
public class TagOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * SP-2026-0001: filled in by the database on insert, from tag_order_number_seq.
     */
    @Generated(event = EventType.INSERT)
    @Column(name = "order_number", nullable = false, length = 20, insertable = false, updatable = false)
    private String orderNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "pet_name", nullable = false, length = 12)
    private String petName;

    @Enumerated(EnumType.STRING)
    @Column(name = "shape", nullable = false, length = 10)
    private TagShape shape;

    @Enumerated(EnumType.STRING)
    @Column(name = "color", nullable = false, length = 10)
    private TagColor color;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    /**
     * Only for the confirmation email.
     */
    @Column(name = "email", length = 255)
    private String email;

    @Column(name = "phone", nullable = false, length = 10)
    private String phone;

    @Column(name = "address", nullable = false, length = 200)
    private String address;

    @Column(name = "city", nullable = false, length = 100)
    private String city;

    @Column(name = "county", nullable = false, length = 50)
    private String county;

    @Column(name = "postal_code", nullable = false, length = 6)
    private String postalCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 20)
    private PaymentMethod paymentMethod;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "subtotal", nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "shipping", nullable = false, precision = 10, scale = 2)
    private BigDecimal shipping;

    @Column(name = "cod_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal codFee;

    @Column(name = "total", nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    private TagOrderStatus status = TagOrderStatus.PLACED;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected TagOrder() {
    }

    public TagOrder(User user, String petName, TagShape shape, TagColor color, Integer quantity,
                    String fullName, String email, String phone, String address, String city, String county,
                    String postalCode, PaymentMethod paymentMethod, BigDecimal unitPrice, BigDecimal subtotal,
                    BigDecimal shipping, BigDecimal codFee, BigDecimal total) {
        this.user = user;
        this.petName = petName;
        this.shape = shape;
        this.color = color;
        this.quantity = quantity;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.city = city;
        this.county = county;
        this.postalCode = postalCode;
        this.paymentMethod = paymentMethod;
        this.unitPrice = unitPrice;
        this.subtotal = subtotal;
        this.shipping = shipping;
        this.codFee = codFee;
        this.total = total;
    }

    public Long getId() {
        return id;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public User getUser() {
        return user;
    }

    public String getPetName() {
        return petName;
    }

    public TagShape getShape() {
        return shape;
    }

    public TagColor getColor() {
        return color;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getAddress() {
        return address;
    }

    public String getCity() {
        return city;
    }

    public String getCounty() {
        return county;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getShipping() {
        return shipping;
    }

    public BigDecimal getCodFee() {
        return codFee;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public TagOrderStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
