package com.nevermiss.security;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nevermiss.user.User;
import com.nevermiss.user.UserService;
import com.nevermiss.user.UserSettings;

@RestController
@RequestMapping("/api/v1/auth")
public class MeController {

    private final UserService userService;

    public MeController(UserService userService) {
        this.userService = userService;
    }

    public record SettingsView(String timeZone, String defaultTone, int bodyRetentionDays,
                               boolean analysisEnabled) {
    }

    public record MeResponse(String id, String email, String displayName, SettingsView settings) {
    }

    @GetMapping("/me")
    public MeResponse me(@AuthenticationPrincipal OidcUser principal) {
        User user = userService.getByGoogleSub(principal.getSubject());
        UserSettings s = userService.getSettings(user.getId());
        return new MeResponse(
                user.getId().toString(),
                user.getEmail(),
                user.getDisplayName(),
                new SettingsView(s.getTimeZone(), s.getDefaultTone(),
                        s.getBodyRetentionDays(), s.isAnalysisEnabled()));
    }
}