package org.example.scheduleservice.config;

import lombok.RequiredArgsConstructor;
import org.example.scheduleservice.dto.StudentDto;
import org.example.scheduleservice.dto.TutorDto;
import org.example.scheduleservice.service.client.StudentClient;
import org.example.scheduleservice.service.client.TutorClient;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProfileResolver {
    private final TutorClient tutorClient;
    private final StudentClient studentClient;

    @Cacheable(cacheNames = "schedule:tutorByUserId", key = "#userId", unless = "#result == null")
    public Optional<TutorDto> getTutorByUser(UUID userId) {
        return tutorClient.findByUserId(userId);
    }

    @Cacheable(cacheNames = "schedule:studentByUserId", key = "#userId", unless = "#result == null")
    public Optional<StudentDto> getStudentByUser(UUID userId) {
        return studentClient.findByUserId(userId);
    }

    @CacheEvict(cacheNames = {"schedule:tutorByUserId", "schedule:studentByUserId"}, key = "#userId")
    public void evictUserCache(UUID userId) {
    }
}
