package com.nevermiss.user;

public record SettingsView(String timeZone, String defaultTone,
                           int bodyRetentionDays, boolean analysisEnabled) {
}