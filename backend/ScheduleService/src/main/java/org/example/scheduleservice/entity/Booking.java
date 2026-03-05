package org.example.scheduleservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.scheduleservice.enums.BookingStatus;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "booking")
public class Booking {
    @Id
    private UUID id;

    private UUID tutorId;

    private UUID studentId;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name="slot_instance_id")
    private UUID slotInstanceId;

    @Column(name = "meeting_url", columnDefinition = "text")
    private String meetingUrl;

    @Enumerated(EnumType.STRING)
    private BookingStatus status;

    private boolean fromTutorSchedule;
}
