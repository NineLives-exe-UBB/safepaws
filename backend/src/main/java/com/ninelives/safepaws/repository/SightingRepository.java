package com.ninelives.safepaws.repository;

import com.ninelives.safepaws.model.Sighting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SightingRepository extends JpaRepository<Sighting, Long> {

    /**
     * The trail of a lost pet, in the order it was seen, with who added each sighting already loaded.
     */
    @Query("""
            select s from Sighting s
            join fetch s.reporter
            where s.announcement.id = :announcementId
            order by s.seenAt asc, s.id asc
            """)
    List<Sighting> findByAnnouncementId(@Param("announcementId") Long announcementId);
}
