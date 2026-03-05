package org.example.chatservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PresenceService {
    private final StringRedisTemplate redis;

    public boolean isUserOnline(UUID userId) {
        Long size = redis.opsForSet().size("presence:user:" + userId.toString());
        return size != null && size > 0;
    }

    public Set<String> listSessions(UUID userId) {
        Set<String> sessions = redis.opsForSet().members("presence:user:" + userId.toString());
        return sessions == null ? Collections.emptySet() : sessions;
    }
}
