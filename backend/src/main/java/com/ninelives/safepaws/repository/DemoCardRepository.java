package com.ninelives.safepaws.repository;

import com.ninelives.safepaws.model.DemoCard;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * The demo cards that payments are checked against.
 */
public interface DemoCardRepository extends JpaRepository<DemoCard, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM DemoCard c WHERE c.cardNumber = :cardNumber")
    Optional<DemoCard> findByCardNumberForUpdate(@Param("cardNumber") String cardNumber);
}
