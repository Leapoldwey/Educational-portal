package org.example.authservice.controller;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import lombok.RequiredArgsConstructor;
import org.example.authservice.utils.KeyProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;

import java.security.interfaces.RSAPublicKey;
import java.util.List;
import java.util.Map;


@RestController
@RequiredArgsConstructor
@RequestMapping("/.well-known")
@Tag(name = "JWKS", description = "Публичные ключи для проверки JWT")
public class JwksController {
    private final KeyProvider keyProvider;

    @Operation(summary = "JWKS", description = "JSON Web Key Set для валидации JWT токенов")
    @ApiResponse(responseCode = "200", description = "OK")
    @SecurityRequirements(value = {})
    @GetMapping("/jwks.json")
    public Map<String, Object> jwks() {
        RSAPublicKey pub = (RSAPublicKey) keyProvider.getDefaultPublicKey();

        RSAKey jwk = new RSAKey.Builder(pub)
                .keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.RS256)
                .keyID(keyProvider.getKid())
                .build();

        return Map.of("keys", List.of(jwk.toPublicJWK().toJSONObject()));
    }
}
