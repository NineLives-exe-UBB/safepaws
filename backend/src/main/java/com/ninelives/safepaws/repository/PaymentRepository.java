package com.ninelives.safepaws.repository;

import com.ninelives.safepaws.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Demo card payments, for boosts and tag orders.
 */
public interface PaymentRepository extends JpaRepository<Payment, Long> {
}
