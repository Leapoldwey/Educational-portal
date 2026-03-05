package org.example.studentservice.service.impl;

import org.example.studentservice.dto.preference.CreatingStudentPreference;
import org.example.studentservice.dto.preference.StudentPreferenceDto;
import org.example.studentservice.dto.preference.UpdatedStudentPreference;
import org.example.studentservice.dto.preference.UpdatingStudentPreference;
import org.example.studentservice.dto.profile.*;
import org.example.studentservice.entity.StudentPreference;
import org.example.studentservice.entity.StudentProfile;
import org.example.studentservice.enums.ProfileStatus;
import org.example.studentservice.exception.BusinessException;
import org.example.studentservice.mapper.StudentPreferenceMapper;
import org.example.studentservice.mapper.StudentProfileMapper;
import org.example.studentservice.metrics.DynamicCounters;
import org.example.studentservice.repository.StudentProfileRepository;
import org.example.studentservice.service.OutboxPublisher;
import org.example.studentservice.service.S3Service;
import org.example.studentservice.service.S3StorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentProfileServiceImplTest {
    @Mock
    private S3Service s3Service;
    @Mock
    private DynamicCounters counters;
    @Mock
    private OutboxPublisher outboxPublisher;
    @Mock
    private S3StorageService s3StorageService;
    @Mock
    private StudentProfileMapper studentProfileMapper;
    @Mock
    private StudentPreferenceMapper studentPreferenceMapper;
    @Mock
    private StudentProfileRepository studentProfileRepository;
    @Mock
    private io.micrometer.core.instrument.Counter metricCounter;

    @InjectMocks
    private StudentProfileServiceImpl service;

    @Captor private ArgumentCaptor<StudentProfile> studentCaptor;
    @Captor private ArgumentCaptor<UUID> uuidCaptor;

    private UUID userId;
    private UUID studentId;
    private UUID profileId;


    @BeforeEach
    void init() {
        userId = UUID.randomUUID();
        studentId = UUID.randomUUID();
        profileId = UUID.randomUUID();
    }
    
    @Test
    void create_dataIsValid_created() {
        // Given
        CreatingStudentProfile creating = mock(CreatingStudentProfile.class);
        StudentProfile profileEntity = mock(StudentProfile.class);
        StudentPreference prefEntity = mock(StudentPreference.class);
        CreatingStudentPreference creatingPref = mock(CreatingStudentPreference.class);
        CreatedStudentProfile createdDto = mock(CreatedStudentProfile.class);
        MultipartFile photo = new MockMultipartFile(
                "photo","fname.jpg","image/jpeg","bytes".getBytes());
        when(creating.preferences()).thenReturn(creatingPref);
        when(studentPreferenceMapper.toEntity(creatingPref)).thenReturn(prefEntity);
        when(studentProfileRepository.existsByUserId(userId)).thenReturn(false);
        when(studentProfileMapper.toEntity(creating)).thenReturn(profileEntity);
        when(s3StorageService.uploadPhoto("photos", photo)).thenReturn("http://s3/photo.jpg");
        when(studentProfileMapper.toCreatedDto(profileEntity)).thenReturn(createdDto);
        when(counters.counter(anyString(), any())).thenReturn(metricCounter);
        when(profileEntity.getId()).thenReturn(profileId);
        when(profileEntity.getUserId()).thenReturn(userId);
        
        // When
        service.create(userId, creating, photo);

        // Then
        verify(studentProfileRepository).existsByUserId(userId);
        verify(studentProfileMapper).toEntity(creating);
        verify(profileEntity).setId(any(UUID.class));
        verify(profileEntity).setUserId(userId);
        verify(profileEntity).setCreatedAt(any(LocalDateTime.class));
        verify(profileEntity).setStatus(ProfileStatus.ACTIVE);
        verify(studentPreferenceMapper).toEntity(creatingPref);
        verify(prefEntity).setId(any(UUID.class));
        verify(prefEntity).setStudent(profileEntity);
        verify(prefEntity).setCreatedAt(any(LocalDateTime.class));
        verify(profileEntity).setPreferences(prefEntity);
        verify(s3StorageService).uploadPhoto("photos", photo);
        verify(profileEntity).setAvatarUrl("http://s3/photo.jpg");
        verify(studentProfileRepository).save(profileEntity);
        verify(outboxPublisher).createProfileEvent(
                eq(profileId),
                eq(userId),
                any(),
                any(LocalDateTime.class)
        );
        verify(counters).counter(eq("student.service.student.processed_total"), any());
        verify(metricCounter).increment();
        verify(studentProfileMapper).toCreatedDto(profileEntity);
    }

    @Test
    void create_userAlreadyExists_throwBusinessException() {
        //given
        CreatingStudentProfile creating = mock(CreatingStudentProfile.class);

        //when
        when(studentProfileRepository.existsByUserId(userId)).thenReturn(true);

        //then
        assertThrows(BusinessException.class, () -> service.create(userId, creating, null));
        verify(studentProfileRepository).existsByUserId(userId);
        verifyNoMoreInteractions(studentProfileMapper, studentProfileRepository, s3StorageService);
    }

    @Test
    void updateStudent_validAndReplacePhoto_updated() {
        //given
        MultipartFile newPhoto = new MockMultipartFile("photo","new.jpg","image/jpeg","new"
                .getBytes());
        StudentProfile existing = mock(StudentProfile.class);
        UpdatingStudentProfile updating = mock(UpdatingStudentProfile.class);
        UpdatedStudentProfile updatedDto = mock(UpdatedStudentProfile.class);
        when(studentProfileRepository.findById(studentId)).thenReturn(Optional.of(existing));
        when(existing.getUserId()).thenReturn(userId);
        when(existing.getAvatarUrl()).thenReturn("http://old");
        doNothing().when(studentProfileMapper).updatingFromDto(updating, existing);
        when(s3StorageService.uploadPhoto("photos", newPhoto)).thenReturn("http://s3/new");
        when(studentProfileMapper.toUpdatedDto(existing)).thenReturn(updatedDto);
        when(counters.counter(anyString(), any())).thenReturn(metricCounter);

        //when
        UpdatedStudentProfile result = service.updateStudent(studentId, false, userId, updating, newPhoto);

        //then
        assertThat(result).isSameAs(updatedDto);
        verify(studentProfileRepository).findById(studentId);
        verify(studentProfileMapper).updatingFromDto(updating, existing);
        verify(s3StorageService).deletePhoto("http://old");
        verify(s3StorageService).uploadPhoto("photos", newPhoto);
        verify(existing).setAvatarUrl("http://s3/new");
        verify(existing).setUpdatedAt(any(LocalDateTime.class));
        verify(studentProfileRepository).save(existing);
        verify(metricCounter).increment();
    }

    @Test
    void updateStudent_notFound_throw() {
        //given
        UpdatingStudentProfile updating = mock(UpdatingStudentProfile.class);
        when(studentProfileRepository.findById(studentId)).thenReturn(Optional.empty());

        //when / then
        assertThrows(BusinessException.class,
                () -> service.updateStudent(studentId, false, UUID.randomUUID(), updating, null));
    }

    @Test
    void updateStudent_accessDenied_throw() {
        //given
        UUID ownerId = UUID.randomUUID();
        UUID caller = UUID.randomUUID();
        StudentProfile existing = mock(StudentProfile.class);
        when(studentProfileRepository.findById(studentId)).thenReturn(Optional.of(existing));
        when(existing.getUserId()).thenReturn(ownerId);

        //when / then
        assertThrows(BusinessException.class,
                () -> service.updateStudent(studentId, false, caller, mock(UpdatingStudentProfile.class), null));
    }

    @Test
    void updatePreference_createNewPreference_success() {
        //given
        StudentProfile profile = mock(StudentProfile.class);
        when(studentProfileRepository.findByIdWithPreference(studentId)).thenReturn(Optional.of(profile));
        when(profile.getUserId()).thenReturn(userId);
        when(profile.getPreferences()).thenReturn(null);
        StudentPreference pref = mock(StudentPreference.class);
        UpdatingStudentPreference dto = mock(UpdatingStudentPreference.class);
        when(studentPreferenceMapper.toEntity(dto)).thenReturn(pref);
        when(studentPreferenceMapper.toUpdatedDto(pref)).thenReturn(mock(UpdatedStudentPreference.class));

        //when
        UpdatedStudentPreference res = service.updatePreference(studentId, false, userId, dto);

        //then
        assertNotNull(res);
        verify(pref).setId(any(UUID.class));
        verify(pref).setStudent(profile);
        verify(pref).setCreatedAt(any(LocalDateTime.class));
        verify(profile).setPreferences(pref);
        verify(studentProfileRepository).save(profile);
    }

    @Test
    void updatePreference_updateExisting_success() {
        //given
        StudentProfile profile = mock(StudentProfile.class);
        StudentPreference pref = mock(StudentPreference.class);
        when(studentProfileRepository.findByIdWithPreference(studentId)).thenReturn(Optional.of(profile));
        when(profile.getUserId()).thenReturn(userId);
        when(profile.getPreferences()).thenReturn(pref);
        UpdatingStudentPreference dto = mock(UpdatingStudentPreference.class);
        doNothing().when(studentPreferenceMapper).updatingFromDto(dto, pref);
        when(studentPreferenceMapper.toUpdatedDto(pref)).thenReturn(mock(UpdatedStudentPreference.class));

        //when
        UpdatedStudentPreference res = service.updatePreference(studentId, false, userId, dto);

        //then
        assertNotNull(res);
        verify(studentPreferenceMapper).updatingFromDto(dto, pref);
        verify(pref).setUpdatedAt(any(LocalDateTime.class));
        verify(pref).setStudent(profile);
        verify(studentProfileRepository).save(profile);
    }

    @Test
    void getAvatarUrl_withAvatar_returnsPresignedUrl() {
        //given
        StudentProfile profile = mock(StudentProfile.class);
        when(studentProfileRepository.findById(studentId)).thenReturn(Optional.of(profile));
        when(profile.getAvatarUrl()).thenReturn("s3://path");
        when(s3Service.presignGetUrl("s3://path", Duration.ofMinutes(15))).thenReturn("presigned");

        //when
        String url = service.getAvatarUrl(studentId);

        //then
        assertThat(url).isEqualTo("presigned");
        verify(s3Service).presignGetUrl("s3://path", Duration.ofMinutes(15));
    }

    @Test
    void getAvatarUrl_noAvatar_returnsNull() {
        //given
        StudentProfile profile = mock(StudentProfile.class);
        when(studentProfileRepository.findById(studentId)).thenReturn(Optional.of(profile));
        when(profile.getAvatarUrl()).thenReturn(null);

        //when
        String url = service.getAvatarUrl(studentId);

        //then
        assertThat(url).isNull();
        verifyNoInteractions(s3Service);
    }

    @Test
    void getAvatarUrl_notFound_throw() {
        //given
        UUID studentId = UUID.randomUUID();
        when(studentProfileRepository.findById(studentId)).thenReturn(Optional.empty());

        //when /then
        assertThrows(BusinessException.class, () -> service.getAvatarUrl(studentId));
    }

    @Test
    void findById_withPreference_returnsDto() {
        //given
        StudentProfile profile = mock(StudentProfile.class);
        StudentProfileDto dto = mock(StudentProfileDto.class);
        when(studentProfileRepository.findByIdWithPreference(studentId)).thenReturn(Optional.of(profile));
        when(studentProfileMapper.toDto(profile)).thenReturn(dto);

        //when
        StudentProfileDto res = service.findById(studentId);

        //then
        assertThat(res).isSameAs(dto);
        verify(studentProfileRepository).findByIdWithPreference(studentId);
    }

    @Test
    void findById_notFound_throw() {
        // given
        UUID studentId = UUID.randomUUID();
        when(studentProfileRepository.findByIdWithPreference(studentId)).thenReturn(Optional.empty());

        //when / then
        assertThrows(BusinessException.class, () -> service.findById(studentId));
    }

    @Test
    void findSlimById_success() {
        //given
        StudentProfile profile = mock(StudentProfile.class);
        StudentSlimDto dto = mock(StudentSlimDto.class);
        when(studentProfileRepository.findById(studentId)).thenReturn(Optional.of(profile));
        when(studentProfileMapper.toSlimDto(profile)).thenReturn(dto);

        //when
        StudentSlimDto res = service.findSlimById(studentId);

        //then
        assertThat(res).isSameAs(dto);
    }

    @Test
    void findByUserId_success_andNotFound() {
        //given
        StudentProfile profile = mock(StudentProfile.class);
        StudentProfileDto dto = mock(StudentProfileDto.class);
        when(studentProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(studentProfileMapper.toDto(profile)).thenReturn(dto);

        //when
        StudentProfileDto res = service.findByUserId(userId);
        assertThat(res).isSameAs(dto);

        //then
        UUID missing = UUID.randomUUID();
        when(studentProfileRepository.findByUserId(missing)).thenReturn(Optional.empty());
        assertThrows(BusinessException.class, () -> service.findByUserId(missing));
    }

    @Test
    void findPreferenceForStudent_success() {
        //given
        StudentProfile profile = mock(StudentProfile.class);
        StudentPreference pref = mock(StudentPreference.class);
        StudentPreferenceDto dto = mock(StudentPreferenceDto.class);
        when(studentProfileRepository.findByIdWithPreference(studentId)).thenReturn(Optional.of(profile));
        when(profile.getPreferences()).thenReturn(pref);
        when(studentPreferenceMapper.toDto(pref)).thenReturn(dto);

        //when / then
        StudentPreferenceDto res = service.findPreferenceForStudent(studentId, UUID.randomUUID());
        assertThat(res).isSameAs(dto);
    }

    @Test
    void findStudentByName_returnsPageMapped() {
        //given
        Pageable pageable = PageRequest.of(0, 10);
        StudentProfile profile = mock(StudentProfile.class);
        StudentProfileForSearching dto = mock(StudentProfileForSearching.class);
        Page<StudentProfile> profilesPage = new PageImpl<>(List.of(profile), pageable, 1);
        when(studentProfileRepository.findAllByName("ivan", pageable)).thenReturn(profilesPage);
        when(studentProfileMapper.toSearchDto(profile)).thenReturn(dto);

        //when / then
        Page<StudentProfileForSearching> res = service.findStudentByName("ivan", pageable);
        assertThat(res.getTotalElements()).isEqualTo(1);
        assertThat(res.getContent()).containsExactly(dto);
    }

    @Test
    void findAll_emptyIds_returnsEmptyPage() {
        //given
        Pageable pageable = PageRequest.of(0, 10);
        Page<UUID> emptyIds = new PageImpl<>(Collections.emptyList(), pageable, 0);
        when(studentProfileRepository.findIds(pageable)).thenReturn(emptyIds);

        //when
        Page<StudentProfileDto> res = service.findAll(pageable);

        //then
        assertThat(res.getContent()).isEmpty();
        assertThat(res.getTotalElements()).isEqualTo(0);
    }

    @Test
    void findAll_idsPresent_mapsAndKeepsOrder() {
        //given
        Pageable pageable = PageRequest.of(0, 10);
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        Page<UUID> idsPage = new PageImpl<>(List.of(id1, id2), pageable, 2);
        StudentProfile p1 = mock(StudentProfile.class);
        StudentProfile p2 = mock(StudentProfile.class);
        StudentProfileDto d1 = mock(StudentProfileDto.class);
        StudentProfileDto d2 = mock(StudentProfileDto.class);
        when(studentProfileRepository.findIds(pageable)).thenReturn(idsPage);
        when(studentProfileRepository.findAllByIdInWithPreference(List.of(id1, id2))).thenReturn(List.of(p2, p1));
        when(studentProfileMapper.toDto(p1)).thenReturn(d1);
        when(studentProfileMapper.toDto(p2)).thenReturn(d2);
        when(p1.getId()).thenReturn(id1);
        when(p2.getId()).thenReturn(id2);

        //when
        Page<StudentProfileDto> res = service.findAll(pageable);

        //then
        assertThat(res.getTotalElements()).isEqualTo(2);
        assertThat(res.getContent()).containsExactly(d1, d2);
    }

    @Test
    void activateStudentProfile_success() {
        //given
        StudentProfile profile = mock(StudentProfile.class);
        StudentProfileDto dto = mock(StudentProfileDto.class);
        when(studentProfileRepository.findById(studentId)).thenReturn(Optional.of(profile));
        when(studentProfileMapper.toDto(profile)).thenReturn(dto);
        when(counters.counter(anyString(), any())).thenReturn(metricCounter);

        //when
        StudentProfileDto res = service.activateStudentProfile(studentId);

        //then
        assertThat(res).isSameAs(dto);
        verify(profile).setStatus(ProfileStatus.ACTIVE);
        verify(studentProfileRepository).save(profile);
        verify(metricCounter).increment();
    }

    @Test
    void activateStudentProfile_notFound_throw() {
        //given
        when(studentProfileRepository.findById(studentId)).thenReturn(Optional.empty());

        //when / then
        assertThrows(BusinessException.class, () -> service.activateStudentProfile(studentId));
    }

    @Test
    void softDeleteById_success_andAccessDenied() {
        //given
        UUID ownerId = UUID.randomUUID();
        StudentProfile profile = mock(StudentProfile.class);
        when(studentProfileRepository.findById(studentId)).thenReturn(Optional.of(profile));
        when(profile.getUserId()).thenReturn(ownerId);
        when(counters.counter(anyString(), any())).thenReturn(metricCounter);

        //when
        service.softDeleteById(ownerId, false, studentId);

        //then
        verify(profile).setStatus(ProfileStatus.ARCHIVED);
        verify(profile).setUpdatedAt(any(LocalDateTime.class));
        verify(studentProfileRepository).save(profile);
        verify(metricCounter).increment();
        UUID other = UUID.randomUUID();
        when(profile.getUserId()).thenReturn(ownerId);
        assertThrows(BusinessException.class, () -> service.softDeleteById(other, false, studentId));
    }

    @Test
    void hardDeleteById_success_andAccessDenied() {
        //given
        UUID ownerId = UUID.randomUUID();
        StudentProfile profile = mock(StudentProfile.class);
        when(studentProfileRepository.findById(studentId)).thenReturn(Optional.of(profile));
        when(profile.getUserId()).thenReturn(ownerId);
        when(counters.counter(anyString(), any())).thenReturn(metricCounter);

        //when
        service.hardDeleteById(ownerId, false, studentId);

        //then
        verify(studentProfileRepository).deleteById(studentId);
        verify(metricCounter).increment();
        UUID other = UUID.randomUUID();
        assertThrows(BusinessException.class, () -> service.hardDeleteById(other, false, studentId));
    }
}