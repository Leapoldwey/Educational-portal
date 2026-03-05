package org.example.notificationservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.notificationservice.enums.SanitizationContext;
import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.PolicyFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class SanitizerService {
    private static final String CACHE_PREFIX = "sanitized:";

    private final StringRedisTemplate redisTemplate;

    private final Map<SanitizationContext, PolicyFactory> policies =
            Map.of(
                    SanitizationContext.NOTIFICATION_HTML, notificationHtmlPolicy(),
                    SanitizationContext.NOTIFICATION_TEXT, textOnlyPolicy()
            );

    public String sanitize(String input, SanitizationContext context) {
        if (input == null || input.isBlank()) {
            return "";
        }

        String cacheKey = CACHE_PREFIX + context.name() + ":" + input.hashCode();

        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return cached;
        }
        try {
            PolicyFactory policy = policies.getOrDefault(
                    context,
                    textOnlyPolicy()
            );

            String sanitized = policy.sanitize(input);
            redisTemplate.opsForValue().set(
                    cacheKey,
                    sanitized,
                    Duration.ofMinutes(15)
            );

            return sanitized;

        } catch (Exception ex) {
            log.error("HTML sanitization failed, context={}", context, ex);
            return "";
        }
    }

    private PolicyFactory notificationHtmlPolicy() {
        return new HtmlPolicyBuilder()
                .allowElements(
                        "p", "br",
                        "strong", "b", "em", "i",
                        "ul", "ol", "li",
                        "span",
                        "a"
                )
                .allowAttributes("href", "title", "target").onElements("a")
                .requireRelNofollowOnLinks()
                .requireRelsOnLinks("noopener", "noreferrer")
                .allowUrlProtocols("http", "https")
                .toFactory();
    }

    private PolicyFactory textOnlyPolicy() {
        return new HtmlPolicyBuilder()
                .disallowElements("*")
                .toFactory();
    }
}
