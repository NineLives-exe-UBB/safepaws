package com.ninelives.safepaws.repository;

import com.ninelives.safepaws.model.TagOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TagOrderRepository extends JpaRepository<TagOrder, Long> {
}
