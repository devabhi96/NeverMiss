package com.nevermiss.user;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "user_settings")
public class UserSettings {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "time_zone", nullable = false)
    private String timeZone = "UTC";

    @Column(name = "default_tone", nullable = false)
    private String defaultTone = "NEUTRAL";

    @Column(name = "body_retention_days", nullable = false)
    private int bodyRetentionDays = 30;

    @Column(name = "task_done_retention_days", nullable = false)
    private int taskDoneRetentionDays = 180;

    @Column(name = "analysis_enabled", nullable = false)
    private boolean analysisEnabled = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected UserSettings() {
    }

    public UserSettings(UUID userId) {
        this.userId = userId;
    }

        public void update(String timeZone, String defaultTone, int bodyRetentionDays,
                       boolean analysisEnabled) {
        this.timeZone = timeZone;
        this.defaultTone = defaultTone;
        this.bodyRetentionDays = bodyRetentionDays;
        this.analysisEnabled = analysisEnabled;
        this.updatedAt = Instant.now();
    }

    public UUID getUserId() { return userId; }
    public String getTimeZone() { return timeZone; }
    public String getDefaultTone() { return defaultTone; }
    public int getBodyRetentionDays() { return bodyRetentionDays; }
    public int getTaskDoneRetentionDays() { return taskDoneRetentionDays; }
    public boolean isAnalysisEnabled() { return analysisEnabled; }
}