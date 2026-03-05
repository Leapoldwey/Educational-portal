package org.example.notificationservice.service.impl;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;
import org.example.notificationservice.dto.notificationPreference.EnabledChannelDto;
import org.example.notificationservice.dto.notificationPreference.NotificationPreferenceDto;
import org.example.notificationservice.dto.notificationPreference.UpdatedNotificationPreference;
import org.example.notificationservice.dto.notificationPreference.UpdatingNotificationPreference;
import org.example.notificationservice.entity.NotificationPreference;
import org.example.notificationservice.enums.NotificationChannel;
import org.example.notificationservice.mapper.NotificationPreferenceMapper;
import org.example.notificationservice.metrics.DynamicCounters;
import org.example.notificationservice.repository.NotificationPreferenceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationPreferenceServiceImplTest {
    @Mock
    private DynamicCounters counters;
    @Mock
    private NotificationPreferenceMapper mapper;
    @Mock
    private NotificationPreferenceRepository repository;
    @Mock
    private Counter counter;

    @InjectMocks
    private NotificationPreferenceServiceImpl service;

    @Test
    void update_newPreference_saved() {
        //given
        UUID userId = UUID.randomUUID();
        UpdatingNotificationPreference dto = mock(UpdatingNotificationPreference.class);
        NotificationPreference entity = new NotificationPreference();
        UpdatedNotificationPreference result = mock();
        when(repository.findByUserId(userId)).thenReturn(Optional.empty());
        when(mapper.toEntity(dto)).thenReturn(entity);
        when(mapper.toUpdatedDto(entity)).thenReturn(result);
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        UpdatedNotificationPreference response = service.update(userId, dto);

        //then
        verify(mapper).toEntity(dto);
        verify(repository).save(entity);
        assertThat(response).isEqualTo(result);
        assertThat(entity.getUserId()).isEqualTo(userId);
        assertThat(entity.getUpdatedAt()).isNotNull();
    }

    @Test
    void update_existingPreference_updated() {
        //given
        UUID userId = UUID.randomUUID();
        UpdatingNotificationPreference dto = mock();
        NotificationPreference entity = new NotificationPreference();
        UpdatedNotificationPreference result = mock();
        when(repository.findByUserId(userId)).thenReturn(Optional.of(entity));
        when(mapper.toUpdatedDto(entity)).thenReturn(result);
        Counter counterMock = mock(io.micrometer.core.instrument.Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        UpdatedNotificationPreference response = service.update(userId, dto);

        //then
        verify(mapper).updateFromDto(dto, entity);
        verify(repository).save(entity);
        assertThat(response).isEqualTo(result);
        assertThat(entity.getUpdatedAt()).isNotNull();
    }

    @Test
    void findByUserId_notExists_returnDefault() {
        /// given
        UUID userId = UUID.randomUUID();
        when(repository.findByUserId(userId)).thenReturn(Optional.empty());

        //when
        NotificationPreferenceDto dto = service.findByUserId(userId);

        //when
        assertThat(dto.userId()).isEqualTo(userId);
        assertThat(dto.channelsEnabled()).containsEntry(NotificationChannel.EMAIL, true);
    }

    @Test
    void findByUserId_exists_returnMapped() {
        //given
        UUID userId = UUID.randomUUID();
        NotificationPreference entity = new NotificationPreference();
        NotificationPreferenceDto dto = mock();
        when(repository.findByUserId(userId)).thenReturn(Optional.of(entity));
        when(mapper.toDto(entity)).thenReturn(dto);

        //when
        NotificationPreferenceDto response = service.findByUserId(userId);

        //then
        verify(mapper).toDto(entity);
        assertThat(response).isEqualTo(dto);
    }

    @Test
    void findEnabledChannels_notExists_returnDefault() {
        //given
        UUID userId = UUID.randomUUID();
        when(repository.findByUserId(userId)).thenReturn(Optional.empty());

        //when
        List<EnabledChannelDto> result = service.findEnabledChannels(userId);

        //then
        assertThat(result).hasSize(1);
        assertThat(result.get(0).channel()).isEqualTo(NotificationChannel.IN_APP);
    }

    @Test
    void findEnabledChannels_exists_returnAll() {
        //given
        UUID userId = UUID.randomUUID();
        NotificationPreference entity = new NotificationPreference();
        entity.setChannelsEnabled(Map.of(NotificationChannel.EMAIL, true));
        when(repository.findByUserId(userId)).thenReturn(Optional.of(entity));

        //when
        List<EnabledChannelDto> result = service.findEnabledChannels(userId);

        //then
        assertThat(result).hasSize(1);
        assertThat(result.get(0).channel()).isEqualTo(NotificationChannel.EMAIL);
    }
}