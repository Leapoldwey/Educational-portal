package org.example.notificationservice.utils;

import lombok.RequiredArgsConstructor;
import org.example.notificationservice.exception.BusinessException;
import org.example.notificationservice.exception.ErrorCode;
import org.springframework.stereotype.Component;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.PrivateKey;
import java.security.spec.MGF1ParameterSpec;
import java.util.Base64;

@Component
@RequiredArgsConstructor
public class NotificationCryptoService {
    private final KeyProvider keyProvider;

    /**
     * Дешифрует base64-строку, зашифрованную публичным ключом получателя методом RSA/OAEP(SHA-256).
     *
     * @param keyId        идентификатор ключа получателя (например "notification")
     * @param base64Cipher стандартный Base64 (не URL-safe) от шифротекста
     * @return расшифрованная строка (UTF-8)
     */
    public String decryptForRecipient(String keyId, String base64Cipher) {
        try {
            PrivateKey privateKey = keyProvider.getPrivateKey(keyId);
            byte[] ct = Base64.getDecoder().decode(base64Cipher);

            Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
            OAEPParameterSpec oaepParams = new OAEPParameterSpec(
                    "SHA-256", "MGF1", new MGF1ParameterSpec("SHA-256"), PSource.PSpecified.DEFAULT
            );
            cipher.init(Cipher.DECRYPT_MODE, privateKey, oaepParams);

            byte[] plain = cipher.doFinal(ct);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.ERROR_DECRYPT, "key.not.found:" + keyId, e);
        } catch (BadPaddingException | IllegalBlockSizeException ex) {
            throw new BusinessException(ErrorCode.ERROR_DECRYPT, "decrypt.failed", ex);
        } catch (GeneralSecurityException ex) {
            throw new BusinessException(ErrorCode.ERROR_DECRYPT, "crypto.error", ex);
        }
    }
}

