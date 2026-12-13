package com.nevermiss.user;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(properties = {
        "spring.security.oauth2.client.registration.google.client-id=test-id",
        "spring.security.oauth2.client.registration.google.client-secret=test-secret",
        "POSTGRES_PASSWORD=test"
})
@Testcontainers
class UserServiceTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    @Autowired
    UserService userService;

    @Autowired
    UserRepository users;

    @Autowired
    UserSettingsRepository settings;

    @Test
    void firstLoginCreatesUserAndSettings() {
        User user = userService.upsertOnLogin("sub-1", "a@example.com", "Alice");

        assertThat(users.findByGoogleSub("sub-1")).isPresent();
        assertThat(settings.findById(user.getId())).isPresent();
    }

    @Test
    void repeatedLoginDoesNotCreateDuplicate() {
        userService.upsertOnLogin("sub-2", "b@example.com", "Bob");
        userService.upsertOnLogin("sub-2", "b-new@example.com", "Bob Renamed");

        long matching = users.findAll().stream()
                .filter(u -> u.getGoogleSub().equals("sub-2"))
                .count();
        assertThat(matching).isEqualTo(1);
        assertThat(users.findByGoogleSub("sub-2").get().getEmail()).isEqualTo("b-new@example.com");
    }
}