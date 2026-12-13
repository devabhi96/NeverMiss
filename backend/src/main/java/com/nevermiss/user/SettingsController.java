package com.nevermiss.user;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nevermiss.security.MeController.SettingsView;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

@RestController
@RequestMapping("/api/v1/users/me/settings")
public class SettingsController {

    private final UserService userService;

    public SettingsController(UserService userService) {
        this.userService = userService;
    }

    public record UpdateSettingsRequest(
            @NotBlank String timeZone,
            @NotNull @Pattern(regexp = "FORMAL|FRIENDLY|CONCISE|NEUTRAL") String defaultTone,
            @NotNull @Min(1) @Max(365) Integer bodyRetentionDays,
            @NotNull Boolean analysisEnabled) {
    }

    @GetMapping
    public SettingsView get(@AuthenticationPrincipal OidcUser principal) {
        User user = userService.getByGoogleSub(principal.getSubject());
        return toView(userService.getSettings(user.getId()));
    }

    @PutMapping
    public SettingsView update(@AuthenticationPrincipal OidcUser principal,
                               @Valid @RequestBody UpdateSettingsRequest request) {
        User user = userService.getByGoogleSub(principal.getSubject());
        UserSettings s = userService.updateSettings(user.getId(), request.timeZone(),
                request.defaultTone(), request.bodyRetentionDays(), request.analysisEnabled());
        return toView(s);
    }

    private SettingsView toView(UserSettings s) {
        return new SettingsView(s.getTimeZone(), s.getDefaultTone(),
                s.getBodyRetentionDays(), s.isAnalysisEnabled());
    }
}