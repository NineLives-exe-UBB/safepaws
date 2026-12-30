package com.ninelives.safepaws.repository;

import com.ninelives.safepaws.model.TagOrder;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * SafePaws Tag orders.
 */
public interface TagOrderRepository extends JpaRepository<TagOrder, Long> {
}
