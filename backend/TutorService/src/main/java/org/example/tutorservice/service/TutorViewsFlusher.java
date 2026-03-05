package org.example.tutorservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.tutorservice.repository.TutorProfileRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TutorViewsFlusher {
    private final StringRedisTemplate redis;
    private final TutorProfileRepository profileRepository;

    private static final String ACTIVE_SET_KEY = "tutors:active";
    private static final String VIEW_KEY_PREFIX = "tutors:views:";

    private static final String LOCK_KEY = "tutors:views:flush:lock";
    private static final Duration LOCK_TTL = Duration.ofSeconds(30);

    @Scheduled(cron = "${app.tutor.views.flush.cron:0 */1 * * * *}")
    public void flushViewsToDb() {
        String lockValue = UUID.randomUUID().toString();
        Boolean locked = redis.opsForValue().setIfAbsent(LOCK_KEY, lockValue, LOCK_TTL);
        if (locked == null || !locked) {
            return;
        }

        try {
            Set<String> tutorIdsSet = redis.opsForSet().members(ACTIVE_SET_KEY);
            if (tutorIdsSet == null || tutorIdsSet.isEmpty()) {
                return;
            }

            List<String> tutorIdList = new ArrayList<>(tutorIdsSet);
            List<String> viewKeys = tutorIdList.stream()
                    .map(id -> VIEW_KEY_PREFIX + id)
                    .collect(Collectors.toList());

            List<String> values = redis.opsForValue().multiGet(viewKeys);
            Map<UUID, Long> deltas = new LinkedHashMap<>();

            for (int i = 0; i < tutorIdList.size(); i++) {
                String idStr = tutorIdList.get(i);
                String val = (values == null || values.size() <= i) ? null : values.get(i);
                if (val == null) {
                    continue;
                }
                try {
                    long delta = Long.parseLong(val);
                    if (delta > 0) deltas.put(UUID.fromString(idStr), delta);
                } catch (NumberFormatException ex) {
                    log.warn("Bad counter {}, deleting", viewKeys.get(i));
                    redis.delete(viewKeys.get(i));
                    redis.opsForSet().remove(ACTIVE_SET_KEY, idStr);
                }
            }

            if (deltas.isEmpty()) return;

            final int CHUNK = 500;
            List<Map.Entry<UUID, Long>> entries = new ArrayList<>(deltas.entrySet());
            for (int from = 0; from < entries.size(); from += CHUNK) {
                int to = Math.min(from + CHUNK, entries.size());
                Map<UUID, Long> chunk = entries.subList(from, to).stream()
                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue,
                                (a, b) -> a, LinkedHashMap::new));
                try {
                    profileRepository.incrementViewsBatch(chunk);
                } catch (Exception ex) {
                    log.error("DB update failed for chunk starting at {}: {}", from, ex.getMessage(), ex);
                    continue;
                }
                List<String> keysToDelete = chunk.keySet().stream()
                        .map(uuid -> VIEW_KEY_PREFIX + uuid.toString())
                        .collect(Collectors.toList());
                redis.delete(keysToDelete);
                Object[] members = chunk.keySet().stream().map(UUID::toString).toArray();
                redis.opsForSet().remove(ACTIVE_SET_KEY, members);
            }

        } catch (Exception e) {
            log.error("Unexpected error while flushing views", e);
        } finally {
            String lua = "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end";
            redis.execute(new DefaultRedisScript<>(lua, Long.class), Collections.singletonList(LOCK_KEY), lockValue);
        }
    }
}

