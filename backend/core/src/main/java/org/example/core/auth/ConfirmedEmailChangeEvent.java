package org.example.core.auth;

import java.time.LocalDateTime;
import java.util.UUID;

public record ConfirmedEmailChangeEvent(UUID id,
                                        UUID userId,
                                        String email,
                                        LocalDateTime enabledAt) { }
