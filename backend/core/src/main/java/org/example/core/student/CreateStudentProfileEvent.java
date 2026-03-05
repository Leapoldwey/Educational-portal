package org.example.core.student;

import java.time.LocalDateTime;
import java.util.UUID;

public record CreateStudentProfileEvent(UUID id, UUID studentId, UUID userId, String displayName, LocalDateTime createdAt){
}
