package org.example.authservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.authservice.security.SecurityConfig;
import org.example.authservice.utils.KeyProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(SecurityConfig.class)
@WebMvcTest(controllers = JwksController.class)
class JwksControllerTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserDetailsService userDetailsService;
    @MockitoBean
    private KeyProvider keyProvider;

    private RSAPublicKey publicKey;
    private String kid = "kid-1";

    @BeforeEach
    void genKey() throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        KeyPair kp = kpg.generateKeyPair();
        publicKey = (RSAPublicKey) kp.getPublic();
    }

    @Test
    void jwks_returnsJwksWithKid() throws Exception {
        //given
        when(keyProvider.getDefaultPublicKey()).thenReturn(publicKey);
        when(keyProvider.getKid()).thenReturn(kid);

        //when
        String json = mvc.perform(get("/.well-known/jwks.json"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        //then
        @SuppressWarnings("unchecked")
        Map<String,Object> m = objectMapper.readValue(json, Map.class);
        assertThat(m).containsKey("keys");
        assertThat(((List<?>) m.get("keys")).size()).isEqualTo(1);
        Map<String, Object> key = (Map<String, Object>) ((java.util.List)m.get("keys")).get(0);
        assertThat(key.get("kid")).isEqualTo(kid);
    }
}