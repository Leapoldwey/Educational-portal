package org.example.authservice.utils;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Getter
@Component
@NoArgsConstructor
public class KeyProvider {
    @Getter
    private String kid;
    @Value("${keys.jwt.keyId}")
    private String defaultSigningKeyId;

    private final Map<String, PublicKey> publicKeys = new ConcurrentHashMap<>();
    private final Map<String, PrivateKey> privateKeys = new ConcurrentHashMap<>();

    @Value("${keys.list:notification,jwt}")
    private String[] configuredKeys;

    @PostConstruct
    public void init() {
        for (String keyId : configuredKeys) {
            loadKeyPair(keyId.trim());
        }

        if (!publicKeys.containsKey(defaultSigningKeyId)) {
            throw new IllegalStateException("Missing default signing key: " + defaultSigningKeyId);
        }

        this.kid = "key-1";
    }

    private void loadKeyPair(String keyId) {
        try {
            PublicKey pubk = KeyUtils.loadPublicKey("keys/local/" + keyId + "_public_key.pem");
            publicKeys.put(keyId, pubk);
        } catch (Exception e) {
            log.warn("Public key not loaded for {}: {}", keyId, e.getMessage());
        }

        try {
            PrivateKey priv = KeyUtils.loadPrivateKey("keys/local/" + keyId + "_private_key.pem");
            if (priv != null) {
                privateKeys.put(keyId, priv);
            }
        } catch (Exception e) {
            log.debug("Private key not loaded for {} (dev only): {}", keyId, e.getMessage());
        }
    }

    public PublicKey getPublicKey(String keyId) {
        PublicKey pk = publicKeys.get(keyId);
        if (pk == null) {
            throw new IllegalArgumentException("Public key not found: " + keyId);
        }
        return pk;
    }

    public PrivateKey getPrivateKey(String keyId) {
        PrivateKey pk = privateKeys.get(keyId);
        if (pk == null) {
            throw new IllegalArgumentException("Private key not found: " + keyId);
        }
        return pk;
    }

    public PublicKey getDefaultPublicKey() {
        return getPublicKey(defaultSigningKeyId);
    }

    public PrivateKey getDefaultPrivateKey() {
        return getPrivateKey(defaultSigningKeyId);
    }
}