package com.nevermiss.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.nevermiss.user.UserService;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class AuthApiTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    @Autowired MockMvc mvc;
    @Autowired UserService userService;

    static final String BODY = """
        {"timeZone":"Asia/Kolkata","defaultTone":"FORMAL",
         "bodyRetentionDays":14,"analysisEnabled":true}""";

    @Test
    void meWithoutLoginIs401() throws Exception {
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void settingsPutWithoutCsrfIs403() throws Exception {
        userService.upsertOnLogin("api-sub-1", "a@example.com", "A");
        mvc.perform(put("/api/v1/users/me/settings")
                .with(oidcLogin().idToken(t -> t.subject("api-sub-1")))
                .contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isForbidden());
    }

    @Test
    void unknownTimeZoneIs400() throws Exception {
        userService.upsertOnLogin("api-sub-2", "b@example.com", "B");
        mvc.perform(put("/api/v1/users/me/settings")
                .with(oidcLogin().idToken(t -> t.subject("api-sub-2"))).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY.replace("Asia/Kolkata", "Mars/Base")))
            .andExpect(status().isBadRequest());
    }

    @Test
    void validUpdateIsSavedAndReturned() throws Exception {
        userService.upsertOnLogin("api-sub-3", "c@example.com", "C");
        mvc.perform(put("/api/v1/users/me/settings")
                .with(oidcLogin().idToken(t -> t.subject("api-sub-3"))).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.timeZone").value("Asia/Kolkata"));

        mvc.perform(get("/api/v1/auth/me")
                .with(oidcLogin().idToken(t -> t.subject("api-sub-3"))))
            .andExpect(jsonPath("$.settings.bodyRetentionDays").value(14));
    }
}