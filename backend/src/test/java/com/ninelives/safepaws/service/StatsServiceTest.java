package com.ninelives.safepaws.service;

import com.ninelives.safepaws.dto.StatsResponse;
import com.ninelives.safepaws.model.AnnouncementStatus;
import com.ninelives.safepaws.model.AnnouncementType;
import com.ninelives.safepaws.repository.AnnouncementRepository;
import com.ninelives.safepaws.repository.SightingRepository;
import com.ninelives.safepaws.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatsServiceTest {

    @Mock
    private AnnouncementRepository announcementRepository;

    @Mock
    private SightingRepository sightingRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private StatsService statsService;

    @Test
    void getStatsUsesCountQueriesAndReturnsTotals() {
        when(announcementRepository.countByStatus(AnnouncementStatus.RESOLVED)).thenReturn(5L);
        when(announcementRepository.countByTypeAndStatus(AnnouncementType.LOST, AnnouncementStatus.ACTIVE))
                .thenReturn(7L);
        when(announcementRepository.countByTypeAndStatus(AnnouncementType.FOUND, AnnouncementStatus.ACTIVE))
                .thenReturn(9L);
        when(sightingRepository.count()).thenReturn(4L);
        when(userRepository.count()).thenReturn(3L);

        StatsResponse stats = statsService.getStats();

        assertThat(stats).isEqualTo(new StatsResponse(5L, 7L, 9L, 4L, 3L));
        verify(announcementRepository).countByStatus(AnnouncementStatus.RESOLVED);
        verify(announcementRepository).countByTypeAndStatus(AnnouncementType.LOST, AnnouncementStatus.ACTIVE);
        verify(announcementRepository).countByTypeAndStatus(AnnouncementType.FOUND, AnnouncementStatus.ACTIVE);
        verify(sightingRepository).count();
        verify(userRepository).count();
        verifyNoMoreInteractions(announcementRepository, sightingRepository, userRepository);
    }
}
