package com.ninelives.safepaws.service;

import com.ninelives.safepaws.dto.AnnouncementFilter;
import com.ninelives.safepaws.dto.AnnouncementRequest;
import com.ninelives.safepaws.dto.AnnouncementResponse;
import com.ninelives.safepaws.dto.AnnouncementSummaryResponse;
import com.ninelives.safepaws.dto.PhotoResponse;
import com.ninelives.safepaws.exception.AnnouncementNotFoundException;
import com.ninelives.safepaws.exception.InvalidFilterException;
import com.ninelives.safepaws.model.Announcement;
import com.ninelives.safepaws.model.AnnouncementStatus;
import com.ninelives.safepaws.model.AnnouncementType;
import com.ninelives.safepaws.model.Species;
import com.ninelives.safepaws.model.User;
import com.ninelives.safepaws.repository.AnnouncementRepository;
import com.ninelives.safepaws.repository.PhotoMetadata;
import com.ninelives.safepaws.repository.PhotoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Service logic only: the repository is mocked, so no database is involved.
 */
@ExtendWith(MockitoExtension.class)
class AnnouncementServiceTest {

    private static final LocalDateTime EVENT_DATE = LocalDateTime.of(2026, 11, 1, 9, 15);
    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 11, 1, 10, 0);
    private static final double CLUJ_LAT = 46.7700;
    private static final double CLUJ_LNG = 23.5900;

    @Mock
    private AnnouncementRepository announcementRepository;

    @Mock
    private PhotoRepository photoRepository;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private AnnouncementService announcementService;

    /**
     * An announcement as it comes back from the database: id and createdAt are set by JPA.
     */
    private static Announcement storedAnnouncement(Long id, Species species, String petName) {
        Announcement announcement = new Announcement();
        ReflectionTestUtils.setField(announcement, "id", id);
        ReflectionTestUtils.setField(announcement, "createdAt", CREATED_AT);
        announcement.setType(AnnouncementType.LOST);
        announcement.setSpecies(species);
        announcement.setPetName(petName);
        announcement.setBreed("Golden Retriever");
        announcement.setColor("Golden");
        announcement.setDistinctiveMarks("Red nylon collar with bell");
        announcement.setEventDate(EVENT_DATE);
        announcement.setLatitude(46.7712);
        announcement.setLongitude(23.6236);
        announcement.setArea("Mărăști, Cluj-Napoca");
        announcement.setContactName("Ion Radu");
        announcement.setContactPhone("0740123456");
        announcement.setOwner(testUser());
        return announcement;
    }

    private static User testUser() {
        User user = new User("owner@example.com", "hashed-password", "Test Owner");
        ReflectionTestUtils.setField(user, "id", 5L);
        return user;
    }

    @Test
    void createCopiesEveryRequestFieldIntoTheSavedEntity() {
        AnnouncementRequest request = new AnnouncementRequest(AnnouncementType.LOST, Species.DOG, "Oscar",
                "Golden Retriever", "Golden", "Red nylon collar with bell", EVENT_DATE, 46.7712, 23.6236,
                "Mărăști, Cluj-Napoca", "Ion Radu", "0740123456", new BigDecimal("200"));
        User owner = testUser();
        when(currentUserService.currentUser()).thenReturn(owner);
        when(announcementRepository.save(any())).thenReturn(storedAnnouncement(15L, Species.DOG, "Oscar"));

        announcementService.create(request);

        ArgumentCaptor<Announcement> captor = ArgumentCaptor.forClass(Announcement.class);
        verify(announcementRepository).save(captor.capture());
        Announcement saved = captor.getValue();
        assertThat(saved.getId()).isNull();
        assertThat(saved.getType()).isEqualTo(AnnouncementType.LOST);
        assertThat(saved.getSpecies()).isEqualTo(Species.DOG);
        assertThat(saved.getPetName()).isEqualTo("Oscar");
        assertThat(saved.getBreed()).isEqualTo("Golden Retriever");
        assertThat(saved.getColor()).isEqualTo("Golden");
        assertThat(saved.getDistinctiveMarks()).isEqualTo("Red nylon collar with bell");
        assertThat(saved.getEventDate()).isEqualTo(EVENT_DATE);
        assertThat(saved.getLatitude()).isEqualTo(46.7712);
        assertThat(saved.getLongitude()).isEqualTo(23.6236);
        assertThat(saved.getArea()).isEqualTo("Mărăști, Cluj-Napoca");
        assertThat(saved.getContactName()).isEqualTo("Ion Radu");
        assertThat(saved.getContactPhone()).isEqualTo("0740123456");
        assertThat(saved.getReward()).isEqualByComparingTo("200");
        assertThat(saved.getStatus()).isEqualTo(AnnouncementStatus.ACTIVE);
        assertThat(saved.getOwner()).isSameAs(owner);
    }

    @Test
    void createReturnsTheSavedAnnouncement() {
        AnnouncementRequest request = new AnnouncementRequest(AnnouncementType.LOST, Species.DOG, "Oscar",
                null, null, null, EVENT_DATE, null, null, "Mărăști, Cluj-Napoca", "Ion Radu", "0740123456", null);

        User owner = testUser();
        Announcement savedAnnouncement = storedAnnouncement(15L, Species.DOG, "Oscar");
        savedAnnouncement.setOwner(owner);

        when(currentUserService.currentUser()).thenReturn(owner);
        when(announcementRepository.save(any())).thenReturn(savedAnnouncement);

        AnnouncementResponse response = announcementService.create(request);

        assertThat(response.id()).isEqualTo(15L);
        assertThat(response.ownerId()).isEqualTo(5L);
        assertThat(response.status()).isEqualTo(AnnouncementStatus.ACTIVE);
        assertThat(response.createdAt()).isEqualTo(CREATED_AT);
        assertThat(response.species()).isEqualTo(Species.DOG);
        assertThat(response.photos()).isEmpty();
    }

    @Test
    void findAllReturnsSummariesInRepositoryOrder() {
        when(announcementRepository.findAll(anySpecification(), any(Sort.class))).thenReturn(List.of(
                storedAnnouncement(13L, Species.DOG, "Max"),
                storedAnnouncement(11L, Species.CAT, "Tom"),
                storedAnnouncement(14L, Species.OTHER, null)));

        List<AnnouncementSummaryResponse> result = announcementService.findAll(AnnouncementFilter.none());

        assertThat(result).extracting(AnnouncementSummaryResponse::id).containsExactly(13L, 11L, 14L);
        AnnouncementSummaryResponse first = result.getFirst();
        assertThat(first.type()).isEqualTo(AnnouncementType.LOST);
        assertThat(first.petName()).isEqualTo("Max");
        assertThat(first.area()).isEqualTo("Mărăști, Cluj-Napoca");
        assertThat(first.latitude()).isEqualTo(46.7712);
        assertThat(first.longitude()).isEqualTo(23.6236);
        assertThat(first.eventDate()).isEqualTo(EVENT_DATE);
        assertThat(first.status()).isEqualTo(AnnouncementStatus.ACTIVE);
        assertThat(first.reward()).isNull();
        assertThat(first.photos()).isEmpty();
    }

    @Test
    void findAllIncludesRewardWhenPresent() {
        Announcement withReward = storedAnnouncement(13L, Species.DOG, "Max");
        withReward.setReward(new BigDecimal("250.00"));
        when(announcementRepository.findAll(anySpecification(), any(Sort.class))).thenReturn(List.of(withReward));

        AnnouncementSummaryResponse result = announcementService.findAll(AnnouncementFilter.none()).getFirst();

        assertThat(result.reward()).isEqualTo(250);
    }

    @Test
    void findAllReturnsNullCoordinatesWhenTheAnnouncementHasNoMapPosition() {
        Announcement withoutPosition = storedAnnouncement(5L, Species.CAT, "Tom");
        withoutPosition.setLatitude(null);
        withoutPosition.setLongitude(null);
        when(announcementRepository.findAll(anySpecification(), any(Sort.class))).thenReturn(List.of(withoutPosition));

        AnnouncementSummaryResponse result = announcementService.findAll(AnnouncementFilter.none()).getFirst();

        assertThat(result.latitude()).isNull();
        assertThat(result.longitude()).isNull();
    }

    @Test
    void findAllIncludesEachAnnouncementsPhotos() {
        when(announcementRepository.findAll(anySpecification(), any(Sort.class))).thenReturn(List.of(
                storedAnnouncement(1L, Species.CAT, "Mitzi"),
                storedAnnouncement(2L, Species.DOG, "Rex")));
        when(photoRepository.findMetadataByAnnouncementIds(List.of(1L, 2L))).thenReturn(List.of(
                new PhotoMetadata(7L, 1L, "image/jpeg", 100L, "mitzi.jpg", true, CREATED_AT),
                new PhotoMetadata(8L, 1L, "image/png", 200L, "mitzi2.png", false, CREATED_AT)));

        List<AnnouncementSummaryResponse> result = announcementService.findAll(AnnouncementFilter.none());

        assertThat(result.get(0).photos()).containsExactly(
                new AnnouncementSummaryResponse.PhotoSummary(7L, "/photos/7", true),
                new AnnouncementSummaryResponse.PhotoSummary(8L, "/photos/8", false));
        assertThat(result.get(1).photos()).isEmpty();
    }

    @Test
    void findAllReturnsTheSpeciesAsTheEnumValue() {
        when(announcementRepository.findAll(anySpecification(), any(Sort.class))).thenReturn(List.of(
                storedAnnouncement(1L, Species.CAT, null),
                storedAnnouncement(2L, Species.DOG, null),
                storedAnnouncement(3L, Species.OTHER, null)));

        assertThat(announcementService.findAll(AnnouncementFilter.none()))
                .extracting(AnnouncementSummaryResponse::species)
                .containsExactly(Species.CAT, Species.DOG, Species.OTHER);
    }

    @Test
    void findAllWithNoAnnouncementsReturnsAnEmptyList() {
        when(announcementRepository.findAll(anySpecification(), any(Sort.class))).thenReturn(List.of());

        assertThat(announcementService.findAll(AnnouncementFilter.none())).isEmpty();
        verify(photoRepository, never()).findMetadataByAnnouncementIds(any());
    }

    @Test
    void findByIdReturnsEveryField() {
        when(announcementRepository.findById(1L)).thenReturn(Optional.of(storedAnnouncement(1L, Species.CAT, "Mitzi")));

        AnnouncementResponse response = announcementService.findById(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.type()).isEqualTo(AnnouncementType.LOST);
        assertThat(response.species()).isEqualTo(Species.CAT);
        assertThat(response.petName()).isEqualTo("Mitzi");
        assertThat(response.breed()).isEqualTo("Golden Retriever");
        assertThat(response.color()).isEqualTo("Golden");
        assertThat(response.distinctiveMarks()).isEqualTo("Red nylon collar with bell");
        assertThat(response.eventDate()).isEqualTo(EVENT_DATE);
        assertThat(response.latitude()).isEqualTo(46.7712);
        assertThat(response.longitude()).isEqualTo(23.6236);
        assertThat(response.area()).isEqualTo("Mărăști, Cluj-Napoca");
        assertThat(response.contactName()).isEqualTo("Ion Radu");
        assertThat(response.contactPhone()).isEqualTo("0740123456");
        assertThat(response.status()).isEqualTo(AnnouncementStatus.ACTIVE);
        assertThat(response.createdAt()).isEqualTo(CREATED_AT);
        assertThat(response.photos()).isEmpty();
    }

    @Test
    void findByIdIncludesThePhotos() {
        when(announcementRepository.findById(1L)).thenReturn(Optional.of(storedAnnouncement(1L, Species.CAT, "Mitzi")));
        when(photoRepository.findMetadataByAnnouncementIds(List.of(1L))).thenReturn(List.of(
                new PhotoMetadata(7L, 1L, "image/jpeg", 100L, "mitzi.jpg", true, CREATED_AT)));

        AnnouncementResponse response = announcementService.findById(1L);

        assertThat(response.photos()).containsExactly(
                new PhotoResponse(7L, 1L, "image/jpeg", 100L, "mitzi.jpg", true, "/photos/7", CREATED_AT));
    }

    @Test
    void findByIdShowsTimesWithoutFractionsOfASecond() {
        Announcement announcement = storedAnnouncement(1L, Species.CAT, "Mitzi");
        announcement.setEventDate(EVENT_DATE.withNano(123_456_789));
        ReflectionTestUtils.setField(announcement, "createdAt", CREATED_AT.withNano(987_654_321));
        when(announcementRepository.findById(1L)).thenReturn(Optional.of(announcement));

        AnnouncementResponse response = announcementService.findById(1L);

        assertThat(response.eventDate()).isEqualTo(EVENT_DATE);
        assertThat(response.createdAt()).isEqualTo(CREATED_AT);
    }

    @Test
    void findByIdThrowsWhenTheAnnouncementDoesNotExist() {
        when(announcementRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> announcementService.findById(999L))
                .isInstanceOf(AnnouncementNotFoundException.class)
                .hasMessage("Announcement not found with id: 999");
    }

    private static Specification<Announcement> anySpecification() {
        return ArgumentMatchers.any();
    }

    private static Announcement at(Announcement announcement, Double latitude, Double longitude) {
        announcement.setLatitude(latitude);
        announcement.setLongitude(longitude);
        return announcement;
    }

    private static AnnouncementFilter locationFilter(Double radiusKm, String sort) {
        return new AnnouncementFilter(null, null, null, null, null, null, CLUJ_LAT, CLUJ_LNG, radiusKm, sort);
    }

    private Sort orderSentToTheRepository() {
        ArgumentCaptor<Sort> captor = ArgumentCaptor.forClass(Sort.class);
        verify(announcementRepository).findAll(anySpecification(), captor.capture());
        return captor.getValue();
    }

    @Test
    void findAllRejectsAnInvalidFilterWithoutQueryingTheDatabase() {
        AnnouncementFilter filter = new AnnouncementFilter(null, null, null, null, null, null,
                null, null, 5.0, null);

        assertThatThrownBy(() -> announcementService.findAll(filter))
                .isInstanceOf(InvalidFilterException.class)
                .satisfies(ex -> assertThat(((InvalidFilterException) ex).getFieldErrors())
                        .extracting(error -> error.field())
                        .containsExactly("radiusKm"));
        verify(announcementRepository, never()).findAll(anySpecification(), any(Sort.class));
    }

    @Test
    void findAllOrdersByNewestEventFirstByDefault() {
        when(announcementRepository.findAll(anySpecification(), any(Sort.class))).thenReturn(List.of());

        announcementService.findAll(AnnouncementFilter.none());

        assertThat(orderSentToTheRepository())
                .isEqualTo(Sort.by(Sort.Order.desc("eventDate"), Sort.Order.desc("id")));
    }

    @Test
    void findAllOrdersByOldestEventFirstWhenAsked() {
        when(announcementRepository.findAll(anySpecification(), any(Sort.class))).thenReturn(List.of());
        AnnouncementFilter filter = new AnnouncementFilter(null, null, null, null, null, null,
                null, null, null, "oldest");

        announcementService.findAll(filter);

        assertThat(orderSentToTheRepository())
                .isEqualTo(Sort.by(Sort.Order.asc("eventDate"), Sort.Order.asc("id")));
    }

    @Test
    void findAllWithoutLocationHasNoDistance() {
        when(announcementRepository.findAll(anySpecification(), any(Sort.class)))
                .thenReturn(List.of(storedAnnouncement(1L, Species.CAT, "Mitzi")));

        assertThat(announcementService.findAll(AnnouncementFilter.none()).getFirst().distanceKm()).isNull();
    }

    @Test
    void findAllWithLocationKeepsOnlyAnnouncementsInsideTheDefaultRadius() {
        when(announcementRepository.findAll(anySpecification(), any(Sort.class))).thenReturn(List.of(
                at(storedAnnouncement(1L, Species.CAT, "Centru"), 46.7690, 23.5900),      // 0.1 km
                at(storedAnnouncement(2L, Species.DOG, "Someseni"), 46.7880, 23.6510),    // 5.1 km
                at(storedAnnouncement(3L, Species.DOG, "Brasov"), 45.6405, 25.6270)));    // ~200 km

        List<AnnouncementSummaryResponse> result = announcementService.findAll(locationFilter(null, null));

        assertThat(result).extracting(AnnouncementSummaryResponse::id).containsExactly(1L, 2L);
        assertThat(result).extracting(AnnouncementSummaryResponse::distanceKm).containsExactly(0.1, 5.1);
    }

    @Test
    void findAllUsesTheRadiusThatWasSent() {
        when(announcementRepository.findAll(anySpecification(), any(Sort.class))).thenReturn(List.of(
                at(storedAnnouncement(1L, Species.CAT, "Centru"), 46.7690, 23.5900),
                at(storedAnnouncement(2L, Species.DOG, "Someseni"), 46.7880, 23.6510)));

        List<AnnouncementSummaryResponse> result = announcementService.findAll(locationFilter(1.0, null));

        assertThat(result).extracting(AnnouncementSummaryResponse::id).containsExactly(1L);
    }

    @Test
    void findAllClosestSortsByDistanceAndKeepsNewestFirstForEqualDistances() {
        // the repository returns newest event first
        when(announcementRepository.findAll(anySpecification(), any(Sort.class))).thenReturn(List.of(
                at(storedAnnouncement(1L, Species.DOG, "far"), 46.7880, 23.6510),
                at(storedAnnouncement(2L, Species.CAT, "near, newer"), 46.7690, 23.5900),
                at(storedAnnouncement(3L, Species.CAT, "near, older"), 46.7690, 23.5900)));

        List<AnnouncementSummaryResponse> result = announcementService.findAll(locationFilter(null, "closest"));

        assertThat(result).extracting(AnnouncementSummaryResponse::id).containsExactly(2L, 3L, 1L);
    }

    @Test
    void findAllWithLocationButNothingInRangeReturnsAnEmptyList() {
        when(announcementRepository.findAll(anySpecification(), any(Sort.class))).thenReturn(List.of(
                at(storedAnnouncement(3L, Species.DOG, "Brasov"), 45.6405, 25.6270)));

        assertThat(announcementService.findAll(locationFilter(null, null))).isEmpty();
        verify(photoRepository, never()).findMetadataByAnnouncementIds(any());
    }

    @Test
    void updateStatusMarksAnnouncementResolved() {
        Announcement announcement = storedAnnouncement(13L, Species.DOG, "Oscar");

        when(announcementRepository.findById(13L))
                .thenReturn(Optional.of(announcement));
        when(announcementRepository.save(announcement))
                .thenReturn(announcement);

        AnnouncementResponse result = announcementService.updateStatus(
                13L, AnnouncementStatus.RESOLVED
        );

        verify(currentUserService).requireOwner(announcement);

        assertThat(result.status()).isEqualTo(AnnouncementStatus.RESOLVED);
        assertThat(announcement.getStatus()).isEqualTo(AnnouncementStatus.RESOLVED);

        verify(announcementRepository).save(announcement);
    }

    @Test
    void updateStatusCanReactivateAnnouncement() {
        Announcement announcement = storedAnnouncement(13L, Species.DOG, "Oscar");
        announcement.setStatus(AnnouncementStatus.RESOLVED);

        when(announcementRepository.findById(13L))
                .thenReturn(Optional.of(announcement));
        when(announcementRepository.save(announcement))
                .thenReturn(announcement);

        AnnouncementResponse result = announcementService.updateStatus(
                13L, AnnouncementStatus.ACTIVE
        );

        verify(currentUserService).requireOwner(announcement);

        assertThat(result.status()).isEqualTo(AnnouncementStatus.ACTIVE);
        assertThat(announcement.getStatus()).isEqualTo(AnnouncementStatus.ACTIVE);

        verify(announcementRepository).save(announcement);
    }

    @Test
    void updateStatusThrowsWhenAnnouncementDoesNotExist() {
        when(announcementRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> announcementService.updateStatus(
                999L, AnnouncementStatus.RESOLVED
        ))
                .isInstanceOf(AnnouncementNotFoundException.class)
                .hasMessageContaining("Announcement not found");

        verify(announcementRepository, never()).save(any(Announcement.class));
    }

    private static AnnouncementRequest editedRequest() {
        return new AnnouncementRequest(AnnouncementType.FOUND, Species.CAT, null, "European", "Black",
                "White patch on the chest", LocalDateTime.of(2026, 10, 30, 8, 0), null, null,
                "Gheorgheni, Cluj-Napoca", "Maria Pop", "+40721000111", null);
    }

    @Test
    void updateReplacesEveryFieldOfTheForm() {
        Announcement announcement = storedAnnouncement(13L, Species.DOG, "Oscar");
        when(announcementRepository.findById(13L)).thenReturn(Optional.of(announcement));
        when(announcementRepository.save(announcement)).thenReturn(announcement);

        AnnouncementResponse result = announcementService.update(13L, editedRequest());

        assertThat(result.type()).isEqualTo(AnnouncementType.FOUND);
        assertThat(result.species()).isEqualTo(Species.CAT);
        // fields left out of the body are cleared, not kept: every field is replaced
        assertThat(result.petName()).isNull();
        assertThat(result.latitude()).isNull();
        assertThat(result.longitude()).isNull();
        assertThat(result.breed()).isEqualTo("European");
        assertThat(result.color()).isEqualTo("Black");
        assertThat(result.distinctiveMarks()).isEqualTo("White patch on the chest");
        assertThat(result.eventDate()).isEqualTo(LocalDateTime.of(2026, 10, 30, 8, 0));
        assertThat(result.area()).isEqualTo("Gheorgheni, Cluj-Napoca");
        assertThat(result.contactName()).isEqualTo("Maria Pop");
        assertThat(result.contactPhone()).isEqualTo("+40721000111");
        verify(announcementRepository).save(announcement);
    }

    @Test
    void updateKeepsTheIdStatusCreationTimeAndPhotos() {
        Announcement announcement = storedAnnouncement(13L, Species.DOG, "Oscar");
        announcement.setStatus(AnnouncementStatus.RESOLVED);
        when(announcementRepository.findById(13L)).thenReturn(Optional.of(announcement));
        when(announcementRepository.save(announcement)).thenReturn(announcement);
        when(photoRepository.findMetadataByAnnouncementIds(List.of(13L))).thenReturn(List.of(
                new PhotoMetadata(7L, 13L, "image/jpeg", 100L, "oscar.jpg", true, CREATED_AT)));

        AnnouncementResponse result = announcementService.update(13L, editedRequest());

        assertThat(result.id()).isEqualTo(13L);
        assertThat(result.status()).isEqualTo(AnnouncementStatus.RESOLVED);
        assertThat(result.createdAt()).isEqualTo(CREATED_AT);
        assertThat(result.photos()).extracting(PhotoResponse::id).containsExactly(7L);
    }

    @Test
    void updateThrowsWhenTheAnnouncementDoesNotExist() {
        when(announcementRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> announcementService.update(999L, editedRequest()))
                .isInstanceOf(AnnouncementNotFoundException.class)
                .hasMessage("Announcement not found with id: 999");

        verify(announcementRepository, never()).save(any(Announcement.class));
    }

    @Test
    void updateStatusRejectsNonOwnerWithoutSaving() {
        Announcement announcement = storedAnnouncement(13L, Species.DOG, "Oscar");

        when(announcementRepository.findById(13L))
                .thenReturn(Optional.of(announcement));

        doThrow(new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You can only change your own announcements"
        )).when(currentUserService).requireOwner(announcement);

        assertThatThrownBy(() -> announcementService.updateStatus(
                13L, AnnouncementStatus.RESOLVED
        ))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode())
                                .isEqualTo(HttpStatus.FORBIDDEN));

        assertThat(announcement.getStatus()).isEqualTo(AnnouncementStatus.ACTIVE);

        verify(announcementRepository, never()).save(any(Announcement.class));
    }

    @Test
    void updateRejectsNonOwnerWithoutSaving() {
        Announcement announcement = storedAnnouncement(13L, Species.DOG, "Oscar");

        when(announcementRepository.findById(13L))
                .thenReturn(Optional.of(announcement));

        doThrow(new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You can only change your own announcements"
        )).when(currentUserService).requireOwner(announcement);

        AnnouncementRequest request = mock(AnnouncementRequest.class);

        assertThatThrownBy(() -> announcementService.update(13L, request))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode())
                                .isEqualTo(HttpStatus.FORBIDDEN));

        verify(currentUserService).requireOwner(announcement);
        verify(announcementRepository, never()).save(any(Announcement.class));
    }

    @Test
    void boostedAnnouncementsComeFirstWithNewestSorting() {
        LocalDateTime now = LocalDateTime.now();

        Announcement regular = storedAnnouncement(1L, Species.CAT, "Regular");
        Announcement boostedNewer = storedAnnouncement(2L, Species.DOG, "Boosted Newer");
        Announcement expired = storedAnnouncement(3L, Species.CAT, "Expired");
        Announcement boostedOlder = storedAnnouncement(4L, Species.DOG, "Boosted Older");

        boostedNewer.setBoostedUntil(now.plusDays(2));
        boostedOlder.setBoostedUntil(now.plusDays(1));
        expired.setBoostedUntil(now.minusDays(1));

        // Repository already returns announcements in newest-first order
        when(announcementRepository.findAll(anySpecification(), any(Sort.class)))
                .thenReturn(List.of(regular, boostedNewer, expired, boostedOlder));

        List<AnnouncementSummaryResponse> result =
                announcementService.findAll(AnnouncementFilter.none());

        // Active boosts first, preserving order inside both groups
        assertThat(result)
                .extracting(AnnouncementSummaryResponse::id)
                .containsExactly(2L, 4L, 1L, 3L);

        assertThat(result.get(0).boostedUntil()).isNotNull();
        assertThat(result.get(2).boostedUntil()).isNull();
    }

    @Test
    void boostedAnnouncementsComeFirstWithOldestSorting() {
        LocalDateTime now = LocalDateTime.now();

        Announcement regularOldest = storedAnnouncement(1L, Species.CAT, "Regular Oldest");
        Announcement boostedOldest = storedAnnouncement(2L, Species.DOG, "Boosted Oldest");
        Announcement boostedNewer = storedAnnouncement(3L, Species.CAT, "Boosted Newer");
        Announcement regularNewest = storedAnnouncement(4L, Species.DOG, "Regular Newest");

        boostedOldest.setBoostedUntil(now.plusDays(1));
        boostedNewer.setBoostedUntil(now.plusDays(2));

        when(announcementRepository.findAll(anySpecification(), any(Sort.class)))
                .thenReturn(List.of(
                        regularOldest, boostedOldest, boostedNewer, regularNewest
                ));

        AnnouncementFilter filter = new AnnouncementFilter(
                null, null, null, null, null, null,
                null, null, null, "oldest"
        );

        List<AnnouncementSummaryResponse> result =
                announcementService.findAll(filter);

        assertThat(result)
                .extracting(AnnouncementSummaryResponse::id)
                .containsExactly(2L, 3L, 1L, 4L);
    }

    @Test
    void boostedAnnouncementsComeFirstWithClosestSorting() {
        LocalDateTime now = LocalDateTime.now();

        Announcement regularNear = at(
                storedAnnouncement(1L, Species.CAT, "Regular Near"),
                46.7690, 23.5900
        );

        Announcement boostedFar = at(
                storedAnnouncement(2L, Species.DOG, "Boosted Far"),
                46.7880, 23.6510
        );

        Announcement boostedNear = at(
                storedAnnouncement(3L, Species.CAT, "Boosted Near"),
                46.7730, 23.5900
        );

        Announcement regularFar = at(
                storedAnnouncement(4L, Species.DOG, "Regular Far"),
                46.7740, 23.5900
        );

        boostedFar.setBoostedUntil(now.plusDays(1));
        boostedNear.setBoostedUntil(now.plusDays(1));

        when(announcementRepository.findAll(anySpecification(), any(Sort.class)))
                .thenReturn(List.of(
                        regularNear, boostedFar, boostedNear, regularFar
                ));

        List<AnnouncementSummaryResponse> result =
                announcementService.findAll(locationFilter(null, "closest"));

        assertThat(result)
                .extracting(AnnouncementSummaryResponse::id)
                .containsExactly(3L, 2L, 1L, 4L);
    }

    @Test
    void aResolvedAnnouncementIsNotPutFirstEvenBeforeItsBoostEnds() {
        Announcement regular = storedAnnouncement(1L, Species.CAT, "Regular");
        Announcement boostedThenResolved = storedAnnouncement(2L, Species.DOG, "Boosted Then Resolved");
        regular.setStatus(AnnouncementStatus.RESOLVED);
        boostedThenResolved.setStatus(AnnouncementStatus.RESOLVED);
        boostedThenResolved.setBoostedUntil(LocalDateTime.now().plusDays(3));

        when(announcementRepository.findAll(anySpecification(), any(Sort.class)))
                .thenReturn(List.of(regular, boostedThenResolved));

        AnnouncementFilter resolved = new AnnouncementFilter(
                null, null, AnnouncementStatus.RESOLVED, null, null, null, null, null, null, null);

        assertThat(announcementService.findAll(resolved))
                .extracting(AnnouncementSummaryResponse::id)
                .containsExactly(1L, 2L);
    }
}
