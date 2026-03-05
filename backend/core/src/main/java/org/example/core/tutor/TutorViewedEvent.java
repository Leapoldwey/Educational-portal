package org.example.core.tutor;

import java.util.UUID;

public record TutorViewedEvent(UUID tutorId,
                               UUID viewerId,
                               String viewerIp,
                               String userAgent,
                               long occurredAt) { }
