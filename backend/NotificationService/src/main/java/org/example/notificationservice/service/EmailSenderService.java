package org.example.notificationservice.service;

import io.micrometer.core.instrument.*;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.example.notificationservice.exception.PermanentEmailException;
import org.example.notificationservice.exception.TransientEmailException;
import org.example.notificationservice.metrics.DynamicCounters;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.MailParseException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmailSenderService {
    private final Timer senderTimer;
    private final DynamicCounters counters;
    private final JavaMailSender mailSender;
    private final MeterRegistry meterRegistry;
    private final DistributionSummary payloadSizeSummary;

    @Value("${spring.mail.username}")
    private String defaultFrom;

    public String send(String recipient, String subject, String htmlBody) {
        byte[] bytes = htmlBody == null ? new byte[0] : htmlBody.getBytes(StandardCharsets.UTF_8);
        payloadSizeSummary.record(bytes.length);

        Timer.Sample sample = Timer.start(meterRegistry);
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());
            helper.setFrom(defaultFrom);
            helper.setTo(recipient);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);

            mailSender.send(mimeMessage);

            System.out.println(htmlBody);

            counters.counter(
                    "notification.send.count", Tags.of("channel", "email", "result", "success"))
                    .increment();
            sample.stop(senderTimer);
            return UUID.randomUUID().toString();

        } catch (MailSendException mse) {
            if (isSpamRejection(mse)) {
                counters.counter(
                        "notification.send.count", Tags.of("channel", "email", "result", "success"))
                        .increment();
                sample.stop(senderTimer);
                throw new PermanentEmailException("spam rejected", mse);
            }
            counters.counter(
                    "notification.send.count", Tags.of("channel", "email", "result", "success"))
                    .increment();
            sample.stop(senderTimer);
            throw new TransientEmailException("transient email sending error", mse);
        } catch (MailAuthenticationException mae) {
            counters.counter(
                    "notification.send.count", Tags.of("channel", "email", "result", "failure"))
                    .increment();
            sample.stop(senderTimer);
            throw new PermanentEmailException("email auth failure", mae);
        } catch (MailParseException mpe) {
            counters.counter(
                    "notification.send.count", Tags.of("channel", "email", "result", "failure"))
                    .increment();
            sample.stop(senderTimer);
            throw new PermanentEmailException("email parse error", mpe);
        } catch (MailException me) {
            counters.counter(
                    "notification.send.count", Tags.of("channel", "email", "result", "failure"))
                    .increment();
            sample.stop(senderTimer);
            throw new TransientEmailException("email provider error", me);
        } catch (Exception ex) {
            counters.counter(
                    "notification.send.count", Tags.of("channel", "email", "result", "failure"))
                    .increment();
            sample.stop(senderTimer);
            throw new TransientEmailException("unexpected email sending error", ex);
        }
    }

    private boolean isSpamRejection(MailSendException mse) {
        Throwable root = ExceptionUtils.getRootCause(mse);
        if (root != null && root.getMessage() != null) {
            String m = root.getMessage();
            return m.contains("5.7.1") || m.toLowerCase().contains("spam");
        }
        return false;
    }
}
