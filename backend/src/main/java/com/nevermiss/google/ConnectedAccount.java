package com.nevermiss.google;

import java.time.Instant;
import java.util.UUID;

import com.nevermiss.common.UuidV7;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "connected_accounts")
public class ConnectedAccount {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "google_email", nullable = false, columnDefinition = "citext")
    private String googleEmail;

    @Column(nullable = false)
    private String status = "ACTIVE";

    @Column(nullable = false)
    private String scopes;

    @Column(name = "refresh_token_encrypted")
    private byte[] refreshTokenEncrypted;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected ConnectedAccount() {
    }

    public ConnectedAccount(UUID userId, String googleEmail, String scopes, byte[] refreshTokenEncrypted) {
        this.id = UuidV7.generate();
        this.userId = userId;
        this.googleEmail = googleEmail;
        this.scopes = scopes;
        this.refreshTokenEncrypted = refreshTokenEncrypted;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getGoogleEmail() { return googleEmail; }
    public String getStatus() { return status; }
    public String getScopes() { return scopes; }
    public byte[] getRefreshTokenEncrypted() { return refreshTokenEncrypted; }
}