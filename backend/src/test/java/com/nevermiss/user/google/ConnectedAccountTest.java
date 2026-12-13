package com.nevermiss.google;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.nevermiss.user.User;
import com.nevermiss.user.UserRepository;
import com.nevermiss.user.UserService;

@SpringBootTest(properties = {
        "spring.security.oauth2.client.registration.google.client-id=test-id",
        "spring.security.oauth2.client.registration.google.client-secret=test-secret",
        "POSTGRES_PASSWORD=test"
})
@Testcontainers
class ConnectedAccountTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    @Autowired
    UserService userService;

    @Autowired
    UserRepository users;

    @Autowired
    ConnectedAccountRepository accounts;

    @Test
    void sameMailboxCannotBeConnectedTwiceByOneUser() {
        User user = userService.upsertOnLogin("acct-sub-1", "owner1@example.com", "Owner One");
        accounts.saveAndFlush(new ConnectedAccount(user.getId(), "mail@example.com", "gmail.readonly", null));

        assertThrows(DataIntegrityViolationException.class, () ->
                accounts.saveAndFlush(new ConnectedAccount(user.getId(), "MAIL@example.com", "gmail.readonly", null)));
    }

    @Test
    void anotherUsersAccountIsNotFound() {
        User owner = userService.upsertOnLogin("acct-sub-2", "owner2@example.com", "Owner Two");
        User stranger = userService.upsertOnLogin("acct-sub-3", "stranger@example.com", "Stranger");
        ConnectedAccount account = accounts.saveAndFlush(
                new ConnectedAccount(owner.getId(), "owner2-mail@example.com", "gmail.readonly", null));

        assertThat(accounts.findByIdAndUserId(account.getId(), owner.getId())).isPresent();
        assertThat(accounts.findByIdAndUserId(account.getId(), stranger.getId())).isEmpty();
    }

    @Test
    void deletingAUserRemovesTheirAccounts() {
        User user = userService.upsertOnLogin("acct-sub-4", "owner4@example.com", "Owner Four");
        ConnectedAccount account = accounts.saveAndFlush(
                new ConnectedAccount(user.getId(), "owner4-mail@example.com", "gmail.readonly", null));
        UUID accountId = account.getId();

        users.deleteById(user.getId());

        assertThat(accounts.findById(accountId)).isEmpty();
    }
}