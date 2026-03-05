package org.example.tutorservice.service.impl;

import jakarta.servlet.http.HttpServletRequest;
import org.example.core.tutor.TutorViewedEvent;
import org.example.tutorservice.dto.LocationDto;
import org.example.tutorservice.dto.credential.TutorCredentialDto;
import org.example.tutorservice.dto.experience.TutorExperienceDto;
import org.example.tutorservice.dto.profile.*;
import org.example.tutorservice.dto.tutorSubject.TutorSubjectDto;
import org.example.tutorservice.entity.TutorCredential;
import org.example.tutorservice.entity.TutorExperience;
import org.example.tutorservice.entity.TutorProfile;
import org.example.tutorservice.entity.TutorSubject;
import org.example.tutorservice.enums.ProfileStatus;
import org.example.tutorservice.enums.TutorGrade;
import org.example.tutorservice.enums.TutorGradeStage;
import org.example.tutorservice.exception.BusinessException;
import org.example.tutorservice.mapper.TutorCredentialMapper;
import org.example.tutorservice.mapper.TutorExperienceMapper;
import org.example.tutorservice.mapper.TutorProfileMapper;
import org.example.tutorservice.mapper.TutorSubjectMapper;
import org.example.tutorservice.metrics.DynamicCounters;
import org.example.tutorservice.repository.TutorCredentialRepository;
import org.example.tutorservice.repository.TutorExperienceRepository;
import org.example.tutorservice.repository.TutorProfileRepository;
import org.example.tutorservice.repository.TutorSubjectRepository;
import org.example.tutorservice.service.OutboxPublisher;
import org.example.tutorservice.service.S3Service;
import org.example.tutorservice.service.S3StorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.data.domain.PageRequest;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.*;

@ExtendWith(MockitoExtension.class)
class TutorProfileServiceImplTest {
    @Mock
    private S3Service s3Service;
    @Mock
    private DynamicCounters counters;
    @Mock
    private OutboxPublisher outboxPublisher;
    @Mock
    private S3StorageService s3StorageService;
    @Mock
    private TutorSubjectMapper tutorSubjectMapper;
    @Mock
    private TutorProfileMapper tutorProfileMapper;
    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;
    @Mock
    private TutorExperienceMapper tutorExperienceMapper;
    @Mock
    private TutorCredentialMapper tutorCredentialMapper;
    @Mock
    private TutorProfileRepository tutorProfileRepository;
    @Mock
    private TutorSubjectRepository tutorSubjectRepository;
    @Mock
    private TutorExperienceRepository tutorExperienceRepository;
    @Mock
    private TutorCredentialRepository tutorCredentialRepository;
    @Mock private Counter counter;

    @InjectMocks private TutorProfileServiceImpl service;

    @Captor
    private ArgumentCaptor<TutorProfile> tutorProfileCaptor;
    @Captor
    private ArgumentCaptor<String> topicCaptor;
    @Captor
    private ArgumentCaptor<String> keyCaptor;
    @Captor
    private ArgumentCaptor<Object> eventCaptor;

    private UUID userId;
    private UUID tutorProfileId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        tutorProfileId = UUID.randomUUID();
    }

    @Test
    void create_whenDataValid_withoutPhoto_returnsCreatedDto_andPublishesEvent() {
        //given
        CreatingTutorProfile creating = new CreatingTutorProfile(
                "Mihail",
                LocalDate.now().minusYears(30),
                "url",
                6,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "SomeInfo",
                BigDecimal.valueOf(500),
                List.of(),
                mock(LocationDto.class),
                "m",
                true
        );
        when(tutorProfileRepository.existsTutorProfileByUserId(userId)).thenReturn(false);
        TutorProfile mapped = new TutorProfile();
        mapped.setDisplayName("Mihail");
        when(tutorProfileMapper.toEntity(creating)).thenReturn(mapped);
        CreatedTutorProfile dto = new CreatedTutorProfile(
                tutorProfileId,
                "Mihail",
                "url",
                LocalDate.now().minusYears(30),
                6,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "SomeInfo",
                BigDecimal.valueOf(500),
                List.of(),
                mock(LocationDto.class),
                "m",
                true,
                LocalDateTime.now()
        );
        when(tutorProfileMapper.toCreatedDto(any())).thenReturn(dto);
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        CreatedTutorProfile result = service.create(userId, creating, null);

        //then
        assertThat(result).isEqualTo(dto);
        verify(tutorProfileRepository).save(tutorProfileCaptor.capture());
        TutorProfile saved = tutorProfileCaptor.getValue();
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getUserId()).isEqualTo(userId);
        assertThat(saved.getStatus()).isEqualTo(ProfileStatus.DRAFT);
        assertThat(saved.getDisplayName()).isEqualTo("Mihail");
        verify(outboxPublisher).createProfileEvent(eq(saved.getId()), eq(userId), eq("Mihail"), any(LocalDateTime.class));
    }

    @Test
    void create_whenProfileExists_throwsBusinessException() {
        //given
        when(tutorProfileRepository.existsTutorProfileByUserId(userId)).thenReturn(true);
        CreatingTutorProfile creating = new CreatingTutorProfile(
                "Mihail",
                LocalDate.now().minusYears(30),
                "url",
                6,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "SomeInfo",
                BigDecimal.valueOf(500),
                List.of(),
                mock(LocationDto.class),
                "m",
                true
        );

        //when / then
        assertThrows(BusinessException.class, () -> service.create(userId, creating, null));
        verify(tutorProfileRepository).existsTutorProfileByUserId(userId);
        verifyNoMoreInteractions(tutorProfileRepository);
        verifyNoInteractions(tutorProfileMapper, outboxPublisher);
    }

    @Test
    void create_withPhoto_uploadsAndSetsAvatarUrl() {
        //given
        MockMultipartFile photo = new MockMultipartFile(
                "photo", "img.jpg", "image/jpeg", new byte[]{1,2,3}
        );
        CreatingTutorProfile creating = new CreatingTutorProfile(
                "Anna",
                LocalDate.now().minusYears(30),
                "url",
                6,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "SomeInfo",
                BigDecimal.valueOf(500),
                List.of(),
                mock(LocationDto.class),
                "m",
                true
        );
        when(tutorProfileRepository.existsTutorProfileByUserId(userId)).thenReturn(false);
        TutorProfile mapped = new TutorProfile();
        mapped.setDisplayName("Anna");
        when(tutorProfileMapper.toEntity(creating)).thenReturn(mapped);
        when(s3StorageService.uploadPhoto(eq("photos"), any())).thenReturn("url");
        when(tutorProfileMapper.toCreatedDto(any())).thenReturn(new CreatedTutorProfile(
                tutorProfileId,
                "Anna",
                "url",
                LocalDate.now().minusYears(30),
                6,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "SomeInfo",
                BigDecimal.valueOf(500),
                List.of(),
                mock(LocationDto.class),
                "m",
                true,
                LocalDateTime.now()
        ));
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        CreatedTutorProfile created = service.create(userId, creating, photo);

        //then
        assertThat(created.displayName()).isEqualTo("Anna");
        verify(s3StorageService).uploadPhoto(eq("photos"), any());
        verify(tutorProfileRepository).save(tutorProfileCaptor.capture());
        assertThat(tutorProfileCaptor.getValue().getAvatarUrl()).isEqualTo("url");
        verify(outboxPublisher).createProfileEvent(any(), eq(userId), eq("Anna"), any(LocalDateTime.class));
    }

    @Test
    void activateTutorProfile_whenExists_setsActive_andPublishesEvent() {
        //given
        TutorProfile profile = new TutorProfile();
        profile.setId(tutorProfileId);
        profile.setUserId(UUID.randomUUID());
        profile.setStatus(ProfileStatus.DRAFT);
        when(tutorProfileRepository.findById(tutorProfileId)).thenReturn(Optional.of(profile));
        when(tutorProfileMapper.toDto(any())).thenReturn(new TutorProfileDto(
                tutorProfileId,
                userId,
                "Anna",
                "url",
                LocalDate.now().minusYears(30),
                6,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "SomeInfo",
                BigDecimal.valueOf(500),
                List.of(),
                mock(LocationDto.class),
                "m",
                true,
                ProfileStatus.ACTIVE,
                10L,
                10,
                List.of(),
                List.of(),
                List.of(),
                LocalDateTime.now(),
                LocalDateTime.now()
                ));
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        TutorProfileDto dto = service.activateTutorProfile(tutorProfileId);

        //then
        verify(tutorProfileRepository).save(tutorProfileCaptor.capture());
        TutorProfile saved = tutorProfileCaptor.getValue();
        assertThat(saved.getStatus()).isEqualTo(ProfileStatus.ACTIVE);
        verify(outboxPublisher).activateProfileEvent(eq(saved.getId()), eq(saved.getUserId()), eq(saved.getDisplayName()), any(LocalDateTime.class));
        assertThat(dto).isNotNull();
    }

    @Test
    void activateTutorProfile_whenNotFound_throwsBusinessException() {
        //given
        when(tutorProfileRepository.findById(tutorProfileId)).thenReturn(Optional.empty());

        //when / then
        assertThrows(BusinessException.class, () -> service.activateTutorProfile(tutorProfileId));
        verifyNoInteractions(outboxPublisher);
    }

    @Test
    void update_whenOwner_updatesAndReplacesPhoto() {
        //given
        MockMultipartFile newPhoto = new MockMultipartFile(
                "photo", "new.jpg", "image/jpeg", new byte[]{1});
        TutorProfile existing = new TutorProfile();
        existing.setId(tutorProfileId);
        existing.setUserId(userId);
        existing.setAvatarUrl("https://old/url.jpg");
        existing.setDisplayName("Old");
        UpdatingTutorProfile updating = new UpdatingTutorProfile(
                "Anna",
                LocalDate.now().minusYears(30),
                "url",
                6,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "SomeInfo",
                BigDecimal.valueOf(500),
                List.of(),
                mock(LocationDto.class),
                "m",
                true);
        when(tutorProfileRepository.findById(tutorProfileId)).thenReturn(Optional.of(existing));
        doAnswer(invocation -> { existing.setDisplayName("NewName"); return null; })
                .when(tutorProfileMapper).updatingFromDto(eq(updating), eq(existing));
        when(s3StorageService.uploadPhoto(eq("photos"), any())).thenReturn("https://bucket/photos/new.jpg");
        when(tutorProfileMapper.toUpdatedDto(existing)).thenReturn(new UpdatedTutorProfile(
                tutorProfileId,
                "Anna",
                "url",
                LocalDate.now().minusYears(30),
                6,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "SomeInfo",
                BigDecimal.valueOf(500),
                List.of(),
                mock(LocationDto.class),
                "m",
                true,
                LocalDateTime.now(),
                LocalDateTime.now()
        ));
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        UpdatedTutorProfile updated = service.update(userId, false, tutorProfileId, updating, newPhoto);

        //then
        verify(s3StorageService).deletePhoto("https://old/url.jpg");
        verify(s3StorageService).uploadPhoto(eq("photos"), any());
        verify(tutorProfileRepository).save(existing);
        outboxPublisher.updateProfileEvent(tutorProfileId, userId, "Anna", LocalDateTime.now());
        assertThat(updated.id()).isEqualTo(tutorProfileId);
    }

    @Test
    void update_whenNotOwnerAndNotAdmin_throwsAccessDenied() {
        //given
        UUID otherUser = UUID.randomUUID();
        TutorProfile existing = new TutorProfile();
        existing.setId(tutorProfileId);
        existing.setUserId(otherUser);
        when(tutorProfileRepository.findById(tutorProfileId)).thenReturn(Optional.of(existing));

        //when / then
        assertThrows(BusinessException.class, () ->
                service.update(userId, false, tutorProfileId, mock(UpdatingTutorProfile.class), null));
        verify(tutorProfileRepository, never()).save(any());
    }

    @Test
    void findTutorProfileById_sendsKafkaEvent_andReturnsDtoWithAggregatedLists() {
        //given
        UUID viewerId = UUID.randomUUID();
        TutorProfile profile = new TutorProfile();
        profile.setId(tutorProfileId);
        profile.setUserId(UUID.randomUUID());
        profile.setDisplayName("D");
        profile.setAvatarUrl("avatar-url");
        profile.setCreatedAt(LocalDateTime.now().minusDays(1));
        profile.setUpdatedAt(LocalDateTime.now());
        TutorExperience exp = new TutorExperience();
        exp.setId(UUID.randomUUID());
        TutorCredential cred = new TutorCredential();
        cred.setId(UUID.randomUUID());
        TutorSubject ts = new TutorSubject();
        ts.setId(UUID.randomUUID());
        ts.setTutor(profile);
        when(tutorProfileRepository.findById(tutorProfileId)).thenReturn(Optional.of(profile));
        when(tutorExperienceRepository.findByTutorId(tutorProfileId)).thenReturn(List.of(exp));
        when(tutorCredentialRepository.findByTutorId(tutorProfileId)).thenReturn(List.of(cred));
        when(tutorSubjectRepository.findByTutorIdWithSubject(tutorProfileId)).thenReturn(List.of(ts));
        when(tutorExperienceMapper.toDto(exp)).thenReturn(mock(TutorExperienceDto.class));
        when(tutorCredentialMapper.toDto(cred)).thenReturn(mock(TutorCredentialDto.class));
        when(tutorSubjectMapper.toDto(ts)).thenReturn(mock(TutorSubjectDto.class));
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getHeader("X-Forwarded-For")).thenReturn(null);
        when(req.getRemoteAddr()).thenReturn("127.0.0.1");
        when(req.getHeader("User-Agent")).thenReturn("ua");

        //when
        service.findTutorProfileById(viewerId, tutorProfileId, req);

        //then
        verify(kafkaTemplate).send(eq("tutor.viewed"), eq(tutorProfileId.toString()), any(TutorViewedEvent.class));
        verify(tutorExperienceMapper).toDto(exp);
        verify(tutorCredentialMapper).toDto(cred);
        verify(tutorSubjectMapper).toDto(ts);
    }

    @Test
    void getAvatarUrl_whenExists_returnsPresignedUrl() {
        //given
        TutorProfile profile = new TutorProfile();
        profile.setId(tutorProfileId);
        profile.setAvatarUrl("avatar-key");
        when(tutorProfileRepository.findById(tutorProfileId)).thenReturn(Optional.of(profile));
        when(s3Service.presignGetUrl("avatar-key", Duration.ofMinutes(15))).thenReturn("presigned-url");

        //when
        String url = service.getAvatarUrl(tutorProfileId);

        //then
        assertThat(url).isEqualTo("presigned-url");
    }

    @Test
    void getAvatarUrl_whenNotFound_throws() {
        //given
        UUID id = UUID.randomUUID();
        when(tutorProfileRepository.findById(id)).thenReturn(Optional.empty());

        //wehn / then
        assertThrows(BusinessException.class, () ->
                service.getAvatarUrl(id));
    }

    @Test
    void findAllTutorProfile_nonEmpty_buildsDtos_withSubjects() {
        //given
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        Page<UUID> idsPage = new PageImpl<>(List.of(id1, id2), PageRequest.of(0,10), 2);
        when(tutorProfileRepository.findActiveIds(any(Pageable.class))).thenReturn(idsPage);
        TutorProfile p1 = new TutorProfile();
        p1.setId(id1);
        p1.setUserId(UUID.randomUUID());
        p1.setDisplayName("A");
        TutorProfile p2 = new TutorProfile();
        p2.setId(id2);
        p2.setUserId(UUID.randomUUID());
        p2.setDisplayName("B");
        when(tutorProfileRepository.findAllActiveByIdIn(List.of(id1, id2))).thenReturn(List.of(p2, p1));

        //when
        Page<TutorProfileDtos> page = service.findAllTutorProfile(PageRequest.of(0,10));

        //then
        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent()).extracting(TutorProfileDtos::id).containsExactly(id1, id2);
    }

    @Test
    void activateAllTutors_onlyAdmin_allowed() {
        //given
        service.activateAllTutors(true);
        verify(tutorProfileRepository).updateTutorProfileActivateAll();

        //when / then
        assertThrows(BusinessException.class, () ->
                service.activateAllTutors(false));
    }

    @Test
    void findByUserId_whenExists_returnsDto() {
        //given
        TutorProfile profile = new TutorProfile();
        profile.setId(UUID.randomUUID());
        profile.setUserId(userId);
        when(tutorProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(tutorProfileMapper.toDto(profile)).thenReturn(new TutorProfileDto(
                profile.getId(),
                userId,
                null,
                null,
                null,
                0,
                null,
                null,
                null, BigDecimal.valueOf(0),
                null,
                null,
                null,
                true,
                null,
                0L,
                0,
                List.of(),
                List.of(),
                List.of(),
                profile.getCreatedAt(),
                profile.getUpdatedAt())
        );

        //when
        TutorProfileDto dto = service.findByUserId(userId);

        //then
        assertThat(dto).isNotNull();
        verify(tutorProfileMapper).toDto(profile);
    }

    @Test
    void findByUserId_whenNotFound_throws() {
        //given
        when(tutorProfileRepository.findByUserId(any())).thenReturn(Optional.empty());

        // when / then
        assertThrows(BusinessException.class, () ->
                service.findByUserId(any()));

    }

    @Test
    void softDelete_byOwner_setsArchived_andPublishesOutbox() {
        //given
        TutorProfile profile = new TutorProfile();
        profile.setId(tutorProfileId);
        profile.setUserId(userId);
        profile.setStatus(ProfileStatus.ACTIVE);
        when(tutorProfileRepository.findById(tutorProfileId)).thenReturn(Optional.of(profile));
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        service.softDelete(userId, false, tutorProfileId);

        //then
        verify(tutorProfileRepository).save(tutorProfileCaptor.capture());
        TutorProfile saved = tutorProfileCaptor.getValue();
        assertThat(saved.getStatus()).isEqualTo(ProfileStatus.ARCHIVED);
        verify(outboxPublisher).deleteProfileEvent(eq(tutorProfileId));
    }

    @Test
    void softDelete_accessDenied_throws() {
        //given
        TutorProfile profile = new TutorProfile();
        profile.setId(UUID.randomUUID());
        profile.setUserId(UUID.randomUUID());
        when(tutorProfileRepository.findById(any())).thenReturn(Optional.of(profile));

        //when / then
        assertThrows(BusinessException.class, () ->
                service.softDelete(userId, false, tutorProfileId));
        verify(tutorProfileRepository, never()).save(any());
    }

    @Test
    void hardDelete_byOwner_deletesAndPublishesOutbox_andCounter() {
        //given
        TutorProfile profile = new TutorProfile();
        profile.setId(tutorProfileId);
        profile.setUserId(userId);
        when(tutorProfileRepository.findById(tutorProfileId)).thenReturn(Optional.of(profile));
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        service.hardDelete(userId, false, tutorProfileId);

        //then
        verify(tutorProfileRepository).deleteById(tutorProfileId);
        verify(outboxPublisher).deleteProfileEvent(tutorProfileId);
    }

    @Test
    void hardDelete_accessDenied_throws() {
        //given
        TutorProfile profile = new TutorProfile();
        profile.setId(UUID.randomUUID());
        profile.setUserId(UUID.randomUUID());
        when(tutorProfileRepository.findById(any())).thenReturn(Optional.of(profile));

        //when / then
        assertThrows(BusinessException.class, () ->
                service.hardDelete(userId, false, tutorProfileId));
        verify(tutorProfileRepository, never()).deleteById(any());
    }
}