package org.example.authservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class RateLimiterService {
    private final StringRedisTemplate redis;

    private static final int EMAIL_LIMIT = 10;
    private static final Duration EMAIL_TTL = Duration.ofHours(1);

    private static final int IP_LIMIT = 50;
    private static final Duration IP_TTL = Duration.ofHours(1);

    public boolean consumeRegisterEmailQuota(String email) {
        String key = "rl:register:email:" + email.toLowerCase();
        Long val = redis.opsForValue().increment(key);
        if (val == 1) {
            redis.expire(key, EMAIL_TTL);
        }
        return val <= EMAIL_LIMIT;
    }

    public boolean consumeLoginEmailQuota(String email) {
        String key = "rl:login:email:" + email.toLowerCase();
        Long val = redis.opsForValue().increment(key);
        if (val == 1) {
            redis.expire(key, EMAIL_TTL);
        }
        return val <= EMAIL_LIMIT;
    }

    public boolean consumeForgotEmailQuota(String email) {
        String key = "rl:forgot:email:" + email.toLowerCase();
        Long val = redis.opsForValue().increment(key);
        if (val == 1) {
            redis.expire(key, EMAIL_TTL);
        }
        return val <= EMAIL_LIMIT;
    }

    public boolean consumeIpForgotQuota(String ip) {
        String key = "rl:forgot:ip:" + ip;
        Long val = redis.opsForValue().increment(key);
        if (val == 1) {
            redis.expire(key, IP_TTL);
        }
        return val <= IP_LIMIT;
    }
}
