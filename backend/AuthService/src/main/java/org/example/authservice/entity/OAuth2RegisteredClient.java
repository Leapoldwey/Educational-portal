package org.example.authservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "oauth2_registered_client")
public class OAuth2RegisteredClient {
    @Id
    private UUID id;

    @Column(name = "client_id", unique = true, nullable = false)
    private String clientId;

    @Column(name = "client_id_issued_at")
    private Instant clientIdIssuedAt;

    @Column(name = "client_secret")
    private String clientSecret;

    @Column(name = "client_secret_expires_at")
    private Instant clientSecretExpiresAt;

    @Column(name = "client_name")
    private String clientName;

    @Column(name = "client_authentication_methods", columnDefinition = "text")
    private String clientAuthenticationMethods;

    @Column(name = "authorization_grant_types", columnDefinition = "text")
    private String authorizationGrantTypes;

    @Column(name = "redirect_uris", columnDefinition = "text")
    private String redirectUris;

    @Column(name = "post_logout_redirect_uris", columnDefinition = "text")
    private String postLogoutRedirectUris;

    @Column(name = "scopes", columnDefinition = "text")
    private String scopes;

    @Column(name = "client_settings", columnDefinition = "text")
    private String clientSettings;

    @Column(name = "token_settings", columnDefinition = "text")
    private String tokenSettings;

}
