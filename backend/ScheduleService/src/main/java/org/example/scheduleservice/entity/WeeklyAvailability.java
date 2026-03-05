package org.example.scheduleservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "weekly_availability")
public class WeeklyAvailability {
    @Id
    private UUID id;

    @Column(name = "tutor_id", nullable = false, unique = true)
    private UUID tutorId;

    @OneToMany(mappedBy = "weeklyAvailability", cascade = CascadeType.ALL, orphanRemoval = true )
    private List<WeeklyTimeSlot> timeSlots = new ArrayList<>();
}
