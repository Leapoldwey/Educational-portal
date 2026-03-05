package org.example.authservice.service;


import lombok.RequiredArgsConstructor;
import org.example.authservice.exception.BusinessException;
import org.example.authservice.exception.ErrorCode;
import org.example.authservice.utils.KeyProvider;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import java.security.PublicKey;
import java.security.spec.MGF1ParameterSpec;
import java.util.Base64;

@Component
@RequiredArgsConstructor
public class CryptoService {
    private final KeyProvider keyProvider;

    public String encryptForRecipient(String keyId, String plain) {
        try {
            PublicKey pub = keyProvider.getPublicKey(keyId);

            Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
            OAEPParameterSpec oaepParams = new OAEPParameterSpec(
                    "SHA-256", "MGF1", new MGF1ParameterSpec("SHA-256"),
                    PSource.PSpecified.DEFAULT);
            cipher.init(Cipher.ENCRYPT_MODE, pub, oaepParams);

            byte[] ct = cipher.doFinal(plain.getBytes(java.nio.charset.StandardCharsets.UTF_8));

            return Base64.getEncoder().encodeToString(ct);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.ERROR_ENCRYPT, keyId, e);
        }
    }
}
