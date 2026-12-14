package com.ninelives.safepaws.repository;

import com.ninelives.safepaws.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
}
