package com.ninelives.safepaws.repository;

import com.ninelives.safepaws.model.Announcement;
import com.ninelives.safepaws.model.AnnouncementStatus;
import com.ninelives.safepaws.model.AnnouncementType;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AnnouncementRepository extends JpaRepository<Announcement, Long>,
        JpaSpecificationExecutor<Announcement> {

    long countByStatus(AnnouncementStatus status);

    /**
     * Every announcement of one owner, active and resolved.
     */
    List<Announcement> findByOwner_Id(Long ownerId, Sort sort);

    long countByTypeAndStatus(AnnouncementType type, AnnouncementStatus status);
}
