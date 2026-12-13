package com.nevermiss.user;

import java.time.Instant;
import java.util.UUID;

import com.nevermiss.common.UuidV7;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class User {

    @Id
    private UUID id;

    @Column(name = "google_sub", nullable = false, unique = true)
    private String googleSub;

    @Column(nullable = false, columnDefinition = "citext")
    private String email;

    @Column(name = "display_name")
    private String displayName;

    @Column(nullable = false)
    private String status = "ACTIVE";

    @Column(name = "deletion_scheduled_at")
    private Instant deletionScheduledAt;

    @Column(name = "llm_disclosure_accepted_at")
    private Instant llmDisclosureAcceptedAt;

    @Column(name = "llm_disclosure_version")
    private String llmDisclosureVersion;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected User() {
    }

    public User(String googleSub, String email, String displayName) {
        this.id = UuidV7.generate();
        this.googleSub = googleSub;
        this.email = email;
        this.displayName = displayName;
    }

    public UUID getId() { return id; }
    public String getGoogleSub() { return googleSub; }
    public String getEmail() { return email; }
    public String getDisplayName() { return displayName; }
    public String getStatus() { return status; }

    public void updateProfile(String email, String displayName) {
        this.email = email;
        this.displayName = displayName;
        this.updatedAt = Instant.now();
    }
}