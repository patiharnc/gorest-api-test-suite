package com.atabank.gorest.tests;

import com.atabank.gorest.client.UserApiClient;
import com.atabank.gorest.config.ConfigManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * JUnit gives each test method its own instance (PER_METHOD lifecycle), so
 * createdUserIds below is safely test-scoped without any manual reset.
 *
 * Every test that creates a user on the shared public GoRest sandbox should
 * call trackForCleanup(id) so @AfterEach can delete it — this keeps the
 * sandbox tidy and keeps tests independent of leftover data from prior runs.
 */
public abstract class BaseTest {

    protected static final Logger log = LoggerFactory.getLogger(BaseTest.class);

    protected UserApiClient userClient;
    protected UserApiClient unauthClient;

    private final List<Long> createdUserIds = new ArrayList<>();

    @BeforeEach
    void setUpClients() {
        userClient = new UserApiClient(ConfigManager.getApiToken());
        unauthClient = new UserApiClient(null);
    }

    protected void trackForCleanup(Long userId) {
        if (userId != null) {
            createdUserIds.add(userId);
        }
    }

    @AfterEach
    void cleanUpCreatedUsers() {
        for (Long id : createdUserIds) {
            try {
                userClient.deleteUser(id);
            } catch (Exception e) {
                log.warn("Cleanup failed for user {}: {}", id, e.getMessage());
            }
        }
    }
}
