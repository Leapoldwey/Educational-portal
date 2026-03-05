package org.example.authservice.aop;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.example.authservice.security.CustomUserDetails;
import org.example.authservice.service.AuditService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AuditAspect {
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    private static final int MAX_JSON = 4096;
    private static final List<String> SENSITIVE_KEYS = List.of("password", "token", "refreshToken", "secret", "otp");

    @Around("@annotation(auditable)")
    public Object around(ProceedingJoinPoint pjp, Auditable auditable) throws Throwable {
        UUID actor = extractActor();

        long start = System.nanoTime();
        boolean success = false;
        Object result = null;
        String error = null;

        Object[] args = pjp.getArgs();
        String method = pjp.getSignature().toShortString();

        try {
            result = pjp.proceed();
            success = true;
            return result;
        } catch (Throwable t) {
            error = t.getClass().getSimpleName() + ": " + t.getMessage();
            throw t;
        } finally {
            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);

            Map<String,Object> details = new LinkedHashMap<>();
            details.put("method", method);
            details.put("args", safeSerializeArgs(args));
            details.put("durationMs", durationMs);
            details.put("success", success);
            if (!success) {
                details.put("error", error);
            }

            details.put("result", safeSerializeResult(result));

            try {
                auditService.log(actor, auditable.action(), auditable.entityType(), details);
            } catch (Exception ex) {
                log.warn("Audit failed: {}", ex.getMessage(), ex);
            }
        }
    }

    private Object safeSerializeArgs(Object[] args) {
        if (args == null || args.length == 0) return List.of();

        try {
            String json = objectMapper.writeValueAsString(args);
            json = maskSensitiveJson(json);
            return truncate(json, MAX_JSON);
        } catch (Exception e) {
            return Arrays.stream(args)
                    .map(a -> a == null ? null : maskToString(a))
                    .collect(Collectors.toList());
        }
    }

    private Object safeSerializeResult(Object result) {
        if (result == null) return null;

        try {
            String json = objectMapper.writeValueAsString(result);
            json = maskSensitiveJson(json);
            return truncate(json, MAX_JSON);
        } catch (Exception e) {
            return maskToString(result);
        }
    }

    private String maskSensitiveJson(String json) {
        String masked = json;
        for (String key : SENSITIVE_KEYS) {
            masked = masked.replaceAll(
                    "(?i)\"" + key + "\"\\s*:\\s*\".*?\"",
                    "\"" + key + "\":\"****\""
            );
        }
        return masked;
    }

    private String truncate(String s, int max) {
        return s.length() > max ? s.substring(0, max) + "..." : s;
    }

    private String maskToString(Object o) {
        try {
            String s = o.toString().trim().replace("\n", "");
            String sl = s.toLowerCase();

            for (String key : SENSITIVE_KEYS) {
                if (sl.contains(key.toLowerCase())) {
                    return "****";
                }
            }

            return truncate(s, 1024);
        } catch (Exception e) {
            return "<?>";
        }
    }


    private UUID extractActor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
        log.info("extractActor auth = {}", auth);
            return null;
        }

        Object principal = auth.getPrincipal();
        log.info("principal class = {}, principal = {}", principal == null ?
                "null" :
                principal.getClass().getName(), principal);

        if (principal instanceof CustomUserDetails cud) {
            return cud.getId();
        }

        if (principal instanceof Jwt jwt) {
            try {
                log.info("extractActor auth = {}", jwt);
                return UUID.fromString(jwt.getSubject());
            } catch (IllegalArgumentException e) {
                return null;
            }
        }

        return null;
    }
}
