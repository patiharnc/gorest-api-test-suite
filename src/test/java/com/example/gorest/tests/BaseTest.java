package com.atabank.gorest.tests;

import com.atabank.gorest.client.UserApiClient;
import com.atabank.gorest.config.ConfigManager;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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

    /**
     * GoRest is a third-party sandbox we don't control, and it does go down (a live
     * Cloudflare tunnel outage was observed while building this suite). Without this
     * check, an outage produces dozens of confusing scattered failures — including
     * NullPointerExceptions where a "user" turns out to be an HTML/JSON error page
     * instead of real data. One fast health check up front turns that into a single
     * clear "this isn't our bug" failure instead.
     *
     * Deliberately fails the build (Assertions.fail) rather than using JUnit's
     * "assumption" mechanism, which would abort quietly and let Maven report
     * BUILD SUCCESS with zero tests run — indistinguishable from "everything passed"
     * to anyone who only checks the exit code. Nothing was actually verified, so the
     * build must not claim success.
     *
     * Runs once per test class (JUnit 5's normal @BeforeAll scope), not once for the
     * entire suite — five cheap checks rather than one, which is a fine trade for the
     * simplicity of not needing a custom suite-level extension.
     */
    @BeforeAll
    static void verifyApiIsReachable() {
        try {
            Response response = new UserApiClient(null).listUsers(Map.of());
            if (response.statusCode() >= 500) {
                Assertions.fail(
                        "GoRest API returned HTTP %d — this looks like a third-party outage, not a bug in this suite. Body: %s"
                                .formatted(response.statusCode(), response.asString()));
            }
        } catch (Exception e) {
            Assertions.fail(
                    "Could not reach GoRest API at all (%s) — this looks like a third-party outage or network issue, not a bug in this suite."
                            .formatted(e.getMessage()), e);
        }
    }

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
