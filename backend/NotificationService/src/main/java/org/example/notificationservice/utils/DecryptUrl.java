package org.example.notificationservice.utils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.core.auth.TokenRequestedEvent;
import org.example.notificationservice.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@RequiredArgsConstructor
public class DecryptUrl {
    private final NotificationCryptoService cryptoService;

    public String getDecryptedUrl(TokenRequestedEvent event, String baseAuthUrl, String confirmUri) {
        String encrypted = event.encrypted();
        String keyId = event.keyId();
        String plain;
        try {
            plain = cryptoService.decryptForRecipient(keyId, encrypted);
        } catch (BusinessException ex) {
            log.error("cannot decrypt token for event {}: {}", event.eventId(), ex.getMessage());
            return "";
        }

        String safeToken = URLEncoder.encode(plain, StandardCharsets.UTF_8);

        return baseAuthUrl + confirmUri + "?token=" + safeToken + "&type=" + event.tokenType();
    }


}
