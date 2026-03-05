package org.example.scheduleservice.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.scheduleservice.dto.booking.BookingCancelledEvent;
import org.example.scheduleservice.dto.booking.BookingConfirmedEvent;
import org.example.scheduleservice.dto.booking.BookingDto;
import org.example.scheduleservice.dto.video.CreateVideoMeetingRequest;
import org.example.scheduleservice.dto.video.VideoMeetingResponse;
import org.example.scheduleservice.service.BookingService;
import org.example.scheduleservice.service.client.VideoClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Duration;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookingEventListener {
    private final BookingService bookingService;
    private final VideoClient videoClient;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onConfirmed(BookingConfirmedEvent event) {
        BookingDto booking = bookingService.findById(event.bookingId());

        int durationMinutes = (int) Duration
                .between(booking.startTime(), booking.endTime())
                .toMinutes();

        Optional<VideoMeetingResponse> joinUrl = videoClient.createMeeting(new CreateVideoMeetingRequest(
                event.bookingId(),
                "booking.events",
                booking.startTime(),
                durationMinutes
        ));

        if (joinUrl.isPresent()) {
            bookingService.attachMeetingLink(event.bookingId(), joinUrl.get().joinUrl());
        } else {
            log.info("Could not create meeting link for booking {}", event.bookingId());
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCanceled(BookingCancelledEvent event) {
        videoClient.deleteMeeting(event.bookingId());
    }
}
