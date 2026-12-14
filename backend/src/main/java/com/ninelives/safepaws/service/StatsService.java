package com.ninelives.safepaws.service;

import com.ninelives.safepaws.dto.StatsResponse;
import com.ninelives.safepaws.model.AnnouncementStatus;
import com.ninelives.safepaws.model.AnnouncementType;
import com.ninelives.safepaws.repository.AnnouncementRepository;
import com.ninelives.safepaws.repository.SightingRepository;
import com.ninelives.safepaws.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Computes public platform statistics using count queries only.
 */
@Service
public class StatsService {

    private final AnnouncementRepository announcementRepository;
    private final SightingRepository sightingRepository;
    private final UserRepository userRepository;

    public StatsService(AnnouncementRepository announcementRepository,
                        SightingRepository sightingRepository,
                        UserRepository userRepository) {
        this.announcementRepository = announcementRepository;
        this.sightingRepository = sightingRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public StatsResponse getStats() {
        return new StatsResponse(
                announcementRepository.countByStatus(AnnouncementStatus.RESOLVED),
                announcementRepository.countByTypeAndStatus(AnnouncementType.LOST, AnnouncementStatus.ACTIVE),
                announcementRepository.countByTypeAndStatus(AnnouncementType.FOUND, AnnouncementStatus.ACTIVE),
                sightingRepository.count(),
                userRepository.count()
        );
    }
}
