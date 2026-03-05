package org.example.scheduleservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class BookingCompletionScheduler {
    private final BookingCompletionService bookingCompletionService;

    @Scheduled(cron = "0 */15 * * * *")
    @Transactional
    public void markCompletedBookings() {
        bookingCompletionService.markCompleted();
    }
}
