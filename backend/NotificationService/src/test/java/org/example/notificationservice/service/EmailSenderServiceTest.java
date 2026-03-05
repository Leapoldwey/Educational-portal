package org.example.notificationservice.service;

import io.micrometer.core.instrument.*;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.example.notificationservice.exception.PermanentEmailException;
import org.example.notificationservice.exception.TransientEmailException;
import org.example.notificationservice.metrics.DynamicCounters;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.MailParseException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailSenderServiceTest {
    @Mock
    private Timer senderTimer;

    @Mock
    private DynamicCounters counters;

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private MeterRegistry meterRegistry;

    @Mock
    private DistributionSummary payloadSizeSummary;

    @InjectMocks
    private EmailSenderService service;

    @BeforeEach
    void init() {
        ReflectionTestUtils.setField(service, "defaultFrom", "test@mail.ru");
    }

    private MimeMessage createMimeMessage() {
        return new MimeMessage((jakarta.mail.Session) null);
    }

    @Test
    void send_success() {
        //give
        MimeMessage mimeMessage = new MimeMessage((Session) null);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doNothing().when(mailSender).send(any(MimeMessage.class));
        MeterRegistry.Config config = mock(MeterRegistry.Config.class);
        when(meterRegistry.config()).thenReturn(config);
        when(config.clock()).thenReturn(Clock.SYSTEM);
        Counter counterMock = mock(Counter.class);
        when(counters.counter(anyString(), any(Tags.class))).thenReturn(counterMock);

        //when
        String result = service.send("test@test.com", "subj", "<p>hello</p>");

        //then
        assertThat(result).isNotBlank();
        verify(mailSender).send(any(MimeMessage.class));
        verify(senderTimer).record(anyLong(), any());
    }

    @Test
    void send_mailSendException_spam() {
        //given
        MimeMessage mimeMessage = createMimeMessage();
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        MessagingException root =
                new MessagingException("550 5.7.1 spam rejection");
        doThrow(new MailSendException("failed", root))
                .when(mailSender)
                .send(any(MimeMessage.class));
        Counter counter = mock(Counter.class);
        when(counters.counter(eq("notification.send.count"), any()))
                .thenReturn(counter);
        Timer.Sample sample = mock(Timer.Sample.class);
        try (MockedStatic<Timer> timerMock = mockStatic(Timer.class)) {
            timerMock.when(() -> Timer.start(meterRegistry))
                    .thenReturn(sample);

            //when / then
            assertThatThrownBy(() ->
                    service.send("u", "s", "b"))
                    .isInstanceOf(PermanentEmailException.class);
            verify(mailSender).send(any(MimeMessage.class));
            verify(counter).increment();
            verify(sample).stop(senderTimer);
        }
    }

    @Test
    void send_mailSendException_notSpam() {
        //given
        MimeMessage mimeMessage = createMimeMessage();
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        MessagingException root =
                new MessagingException("temporary smtp error");
        doThrow(new MailSendException("failed", root))
                .when(mailSender)
                .send(any(MimeMessage.class));
        Counter counter = mock(Counter.class);
        when(counters.counter(eq("notification.send.count"), any()))
                .thenReturn(counter);
        Timer.Sample sample = mock(Timer.Sample.class);
        try (MockedStatic<Timer> timerMock = mockStatic(Timer.class)) {
            timerMock.when(() -> Timer.start(meterRegistry))
                    .thenReturn(sample);

            //when / then
            assertThatThrownBy(() ->
                    service.send("u", "s", "b"))
                    .isInstanceOf(TransientEmailException.class);
            verify(mailSender).send(any(MimeMessage.class));
            verify(counter).increment();
            verify(sample).stop(senderTimer);
        }
    }

    @Test
    void send_authenticationException() {
        //given
        MimeMessage mimeMessage = createMimeMessage();
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new MailAuthenticationException("auth"))
                .when(mailSender)
                .send(any(MimeMessage.class));
        Counter counter = mock(Counter.class);
        when(counters.counter(eq("notification.send.count"), any()))
                .thenReturn(counter);
        Timer.Sample sample = mock(Timer.Sample.class);
        try (MockedStatic<Timer> timerMock = mockStatic(Timer.class)) {
            timerMock.when(() -> Timer.start(meterRegistry))
                    .thenReturn(sample);

            //when / then
            assertThatThrownBy(() ->
                    service.send("u", "s", "b"))
                    .isInstanceOf(PermanentEmailException.class);
            verify(mailSender).send(any(MimeMessage.class));
            verify(counter).increment();
            verify(sample).stop(senderTimer);
        }
    }

    @Test
    void send_parseException() {
        //given
        MimeMessage mimeMessage = createMimeMessage();
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new MailParseException("parse"))
                .when(mailSender)
                .send(any(MimeMessage.class));
        Counter counter = mock(Counter.class);
        when(counters.counter(eq("notification.send.count"), any()))
                .thenReturn(counter);
        Timer.Sample sample = mock(Timer.Sample.class);
        try (MockedStatic<Timer> timerMock = mockStatic(Timer.class)) {
            timerMock.when(() -> Timer.start(meterRegistry))
                    .thenReturn(sample);

            //when /then
            assertThatThrownBy(() ->
                    service.send("u", "s", "b"))
                    .isInstanceOf(PermanentEmailException.class);
            verify(mailSender).send(any(MimeMessage.class));
            verify(counter).increment();
            verify(sample).stop(senderTimer);
        }
    }

    @Test
    void send_genericMailException() {
        //given
        MimeMessage mimeMessage = createMimeMessage();
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new MailException("provider") {})
                .when(mailSender)
                .send(any(MimeMessage.class));
        Counter counter = mock(Counter.class);
        when(counters.counter(eq("notification.send.count"), any()))
                .thenReturn(counter);
        Timer.Sample sample = mock(Timer.Sample.class);
        try (MockedStatic<Timer> timerMock = mockStatic(Timer.class)) {
            timerMock.when(() -> Timer.start(meterRegistry))
                    .thenReturn(sample);

            //when / then
            assertThatThrownBy(() ->
                    service.send("u", "s", "b"))
                    .isInstanceOf(TransientEmailException.class);
            verify(mailSender).send(any(MimeMessage.class));
            verify(counter).increment();
            verify(sample).stop(senderTimer);
        }
    }

    @Test
    void send_unexpectedException() {
        //given
        MimeMessage mimeMessage = createMimeMessage();
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new RuntimeException("boom"))
                .when(mailSender)
                .send(any(MimeMessage.class));
        Counter counter = mock(Counter.class);
        when(counters.counter(eq("notification.send.count"), any()))
                .thenReturn(counter);
        Timer.Sample sample = mock(Timer.Sample.class);
        try (MockedStatic<Timer> timerMock = mockStatic(Timer.class)) {
            timerMock.when(() -> Timer.start(meterRegistry))
                    .thenReturn(sample);

            //when / then
            assertThatThrownBy(() ->
                    service.send("u", "s", "b"))
                    .isInstanceOf(TransientEmailException.class);
            verify(mailSender).send(any(MimeMessage.class));
            verify(counter).increment();
            verify(sample).stop(senderTimer);
        }
    }
}