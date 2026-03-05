package org.example.videointegrationservice.service;

import lombok.RequiredArgsConstructor;
import org.example.videointegrationservice.dto.ZoomTokenResponse;
import org.example.videointegrationservice.service.client.ZoomAuthClient;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class ZoomTokenService {
    private final ZoomAuthClient authClient;
    private final RedisTemplate<String, String> redis;

    private static final String KEY = "zoom:access_token";

    public String getAccessToken() {

        String cached = redis.opsForValue().get(KEY);
        if (cached != null) {
            return cached;
        }

        ZoomTokenResponse response = authClient.fetchToken();

        redis.opsForValue().set(
                KEY,
                response.accessToken(),
                Duration.ofSeconds(response.expiresIn() - 60)
        );



        return response.accessToken();
    }
}
