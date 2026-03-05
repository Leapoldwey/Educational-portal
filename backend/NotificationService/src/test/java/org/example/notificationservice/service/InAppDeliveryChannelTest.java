package org.example.notificationservice.service;

import io.micrometer.core.instrument.*;
import org.example.notificationservice.dto.DeliveryResult;
import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.metrics.DynamicCounters;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class InAppDeliveryChannelTest {
    @Mock
    private Timer sendTimer;
    @Mock
    private DynamicCounters counters;
    @Mock
    private MeterRegistry meterRegistry;
    @Mock
    private DistributionSummary payloadSizeSummary;
    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @InjectMocks
    private InAppDeliveryChannel channel;

    @Test
    void send_whenKafkaSendSucceeds_recordsMetrics_and_returnsSuccessResult() {
        //given
        ReflectionTestUtils.setField(channel, "topic", "ws-topic");
        CompletableFuture<SendResult<String, Object>> future = new CompletableFuture<>();
        future.complete(new SendResult<>(null, null));
        Timer.Sample sampleMock = mock(Timer.Sample.class);
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);
        try (var mockedTimer = mockStatic(Timer.class)) {
            mockedTimer.when(() -> Timer.start(meterRegistry)).thenReturn(sampleMock);
            when(kafkaTemplate.send(eq("ws-topic"), anyString(), any())).thenReturn(future);
            Notification notification = new Notification();
            notification.setId(UUID.randomUUID());
            notification.setUserId(UUID.randomUUID());
            notification.setTitle("t");
            notification.setBody("<p>hello</p>");
            notification.setCreatedAt(java.time.Instant.now());

            // when
            DeliveryResult result = channel.send(notification);

            // then
            assertThat(result).isNotNull();
            assertThat(result.success()).isTrue();
            verify(payloadSizeSummary).record(anyDouble());
            ArgumentCaptor<Tags> tagsCaptor = ArgumentCaptor.forClass(Tags.class);
            verify(counters).counter(eq("notification.send.count"), tagsCaptor.capture());
            Tags tags = tagsCaptor.getValue();
            assertThat(tags.stream().anyMatch(t -> t.getKey().equals("channel") && t.getValue().equals("in_app"))).isTrue();
            assertThat(tags.stream().anyMatch(t -> t.getKey().equals("result") && t.getValue().equals("success"))).isTrue();
            verify(sampleMock).stop(sendTimer);
        }
    }

    @Test
    void send_whenKafkaSendFails_recordsFailure_and_returnsFailureResult() throws Exception {
        //given
        ReflectionTestUtils.setField(channel, "topic", "ws-topic");
        CompletableFuture<SendResult<String, Object>> future = new CompletableFuture<>();
        future.completeExceptionally(new TimeoutException("timeout"));
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);
        Timer.Sample sampleMock = mock(Timer.Sample.class);
        try (var mockedTimer = mockStatic(Timer.class)) {
            mockedTimer.when(() -> Timer.start(meterRegistry)).thenReturn(sampleMock);
            when(kafkaTemplate.send(eq("ws-topic"), anyString(), any())).thenReturn(future);
            Notification notification = new Notification();
            notification.setId(UUID.randomUUID());
            notification.setUserId(UUID.randomUUID());
            notification.setTitle("t");
            notification.setBody("plain text");
            notification.setCreatedAt(java.time.Instant.now());

            // when
            DeliveryResult result = channel.send(notification);

            //then
            assertThat(result).isNotNull();
            assertThat(result.success()).isFalse();
            assertThat(result.retryable()).isTrue();
            ArgumentCaptor<Tags> tagsCaptor = ArgumentCaptor.forClass(Tags.class);
            verify(counters).counter(eq("notification.send.count"), tagsCaptor.capture());
            Tags tags = tagsCaptor.getValue();
            assertThat(tags.stream().anyMatch(t -> t.getKey().equals("result") && t.getValue().equals("failure"))).isTrue();
            verify(sampleMock).stop(sendTimer);
        }
    }
}