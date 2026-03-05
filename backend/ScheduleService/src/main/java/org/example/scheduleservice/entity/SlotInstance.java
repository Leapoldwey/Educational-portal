package org.example.scheduleservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.scheduleservice.enums.SlotInstanceStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "slot_instance")
public class SlotInstance {
    @Id
    private UUID id;

    @Column(name="availability_slot_id", nullable = false)
    private UUID availabilitySlotId;

    @Column(name="tutor_id", nullable = false)
    private UUID tutorId;

    @Column(nullable = false)
    private LocalDate date;

    @Column(name="start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name="end_time", nullable = false)
    private LocalDateTime endTime;

    @Enumerated(EnumType.STRING)
    private SlotInstanceStatus status;

    @Column(name="booking_id")
    private UUID bookingId;

    @Version
    private Long version;
}
