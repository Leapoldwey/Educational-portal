package org.example.notificationservice.service.impl;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;
import org.example.notificationservice.dto.notificationTemplate.CreatedNotificationTemplate;
import org.example.notificationservice.dto.notificationTemplate.CreatingNotificationTemplate;
import org.example.notificationservice.dto.notificationTemplate.UpdatedNotificationTemplate;
import org.example.notificationservice.dto.notificationTemplate.UpdatingNotificationTemplate;
import org.example.notificationservice.entity.NotificationTemplate;
import org.example.notificationservice.exception.BusinessException;
import org.example.notificationservice.mapper.NotificationTemplateMapper;
import org.example.notificationservice.metrics.DynamicCounters;
import org.example.notificationservice.repository.NotificationTemplateRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationTemplateServiceImplTest {
    @Mock
    private DynamicCounters counters;
    @Mock
    private NotificationTemplateMapper mapper;
    @Mock
    private NotificationTemplateRepository repository;
    @Mock
    private Counter counter;

    @InjectMocks
    private NotificationTemplateServiceImpl service;

    @Test
    void save_valid_created() {
        //given
        CreatingNotificationTemplate dto =
                new CreatingNotificationTemplate("code","name","desc","sub","body");
        NotificationTemplate entity = new NotificationTemplate();
        CreatedNotificationTemplate created = mock();
        when(repository.existsByCode("code")).thenReturn(false);
        when(mapper.toEntity(dto)).thenReturn(entity);
        when(mapper.toCreatedDto(entity)).thenReturn(created);
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        CreatedNotificationTemplate result = service.save(dto);

        //then
        verify(repository).save(entity);
        assertThat(entity.getId()).isNotNull();
        assertThat(entity.getCreatedAt()).isNotNull();
        assertThat(result).isEqualTo(created);
    }

    @Test
    void save_duplicate_throwException() {
        //given
        CreatingNotificationTemplate dto =
                new CreatingNotificationTemplate("code","name","d","s","b");

        //when
        when(repository.existsByCode("code")).thenReturn(true);

        //then
        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void update_exists_updated() {
        //given
        UUID id = UUID.randomUUID();
        UpdatingNotificationTemplate dto = new UpdatingNotificationTemplate("c","n","d","s","b");
        NotificationTemplate entity = new NotificationTemplate();
        UpdatedNotificationTemplate updated = mock();
        when(repository.findById(id)).thenReturn(Optional.of(entity));
        when(mapper.toUpdatedDto(entity)).thenReturn(updated);
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        UpdatedNotificationTemplate result = service.update(id, dto);

        //then
        verify(mapper).updateFromDto(dto, entity);
        verify(repository).save(entity);
        assertThat(entity.getUpdatedAt()).isNotNull();
        assertThat(result).isEqualTo(updated);
    }

    @Test
    void update_notFound_throwException() {
        //given
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        //when / then
        assertThatThrownBy(() -> service.update(id, mock()))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void delete_exists_deleted() {
        //given
        UUID id = UUID.randomUUID();
        when(repository.existsById(id)).thenReturn(true);
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        service.deleteById(id);

        //then
        verify(repository).deleteById(id);
    }

    @Test
    void delete_notFound_throwException() {
        //given
        UUID id = UUID.randomUUID();
        when(repository.existsById(id)).thenReturn(false);

        //when / then
        assertThatThrownBy(() -> service.deleteById(id))
                .isInstanceOf(BusinessException.class);
    }

}