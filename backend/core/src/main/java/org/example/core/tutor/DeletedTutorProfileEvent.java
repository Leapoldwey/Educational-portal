package org.example.core.tutor;

import java.util.UUID;

public record DeletedTutorProfileEvent(UUID id, UUID tutorId){
}
