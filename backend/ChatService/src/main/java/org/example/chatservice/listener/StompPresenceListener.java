package org.example.chatservice.listener;

import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;
import java.time.Duration;

@Component
@RequiredArgsConstructor
public class StompPresenceListener {
    private final StringRedisTemplate redis;
    private static final Duration PRESENCE_TTL = Duration.ofMinutes(30);

    @EventListener
    public void handleSessionConnected(SessionConnectedEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        Principal principal = headerAccessor.getUser();
        String sessionId = headerAccessor.getSessionId();
        if (principal == null || sessionId == null) {
            return;
        }

        String userId = principal.getName();
        String userKey = "presence:user:" + userId;
        String sessionKey = "session:" + sessionId;

        redis.opsForSet().add(userKey, sessionId);
        redis.expire(userKey, PRESENCE_TTL);

        redis.opsForValue().set(sessionKey, userId, PRESENCE_TTL);
    }

    @EventListener
    public void handleSessionDisconnected(SessionDisconnectEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = headerAccessor.getSessionId();
        if (sessionId == null) {
            return;
        }

        String sessionKey = "session:" + sessionId;
        String userId = redis.opsForValue().get(sessionKey);
        redis.delete(sessionKey);
        if (userId != null) {
            String userKey = "presence:user:" + userId;
            redis.opsForSet().remove(userKey, sessionId);
            Long size = redis.opsForSet().size(userKey);
            if (size == null || size == 0) {
                redis.delete(userKey);
            }
        } else {
            Principal principal = headerAccessor.getUser();
            if (principal != null) {
                redis.opsForSet().remove("presence:user:" + principal.getName(), sessionId);
            }
        }
    }
}