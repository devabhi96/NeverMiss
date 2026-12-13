package com.nevermiss.user;

import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository users;
    private final UserSettingsRepository settings;

    public UserService(UserRepository users, UserSettingsRepository settings) {
        this.users = users;
        this.settings = settings;
    }

    @Transactional
    public User upsertOnLogin(String googleSub, String email, String displayName) {
        return users.findByGoogleSub(googleSub)
                .map(existing -> {
                    existing.updateProfile(email, displayName);
                    return existing;
                })
                .orElseGet(() -> {
                    User created = users.save(new User(googleSub, email, displayName));
                    settings.save(new UserSettings(created.getId()));
                    return created;
                });
    }

        @Transactional(readOnly = true)
    public User getByGoogleSub(String googleSub) {
        return users.findByGoogleSub(googleSub)
                .orElseThrow(() -> new IllegalStateException("Signed-in user has no database row"));
    }

    @Transactional(readOnly = true)
    public UserSettings getSettings(UUID userId) {
        return settings.findById(userId)
                .orElseThrow(() -> new IllegalStateException("User has no settings row"));
    }


}