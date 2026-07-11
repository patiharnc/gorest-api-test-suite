package com.atabank.gorest.tests;

import com.atabank.gorest.model.User;
import com.atabank.gorest.util.TestDataFactory;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ThreadLocalRandom;

import static com.atabank.gorest.util.ResponseAssertions.assertStatus;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

@Tag("not-found")
@DisplayName("Not found handling")
class UserNotFoundTests extends BaseTest {

    // Deliberately outside GoRest's real ID range so it's guaranteed not to exist.
    private static long nonExistentUserId() {
        return 900_000_000L + ThreadLocalRandom.current().nextInt(1, 1_000_000);
    }

    @Test
    @DisplayName("GET /users/{id} for a non-existent user returns 404 with a schema-conformant error body")
    void getUser_nonExistentId_returns404() {
        Response response = userClient.getUser(nonExistentUserId());

        assertStatus(response, 404);
        // Representative check that 404 bodies conform to GoRest's {"message": "..."} contract.
        response.then().assertThat().body(matchesJsonSchemaInClasspath("schemas/error-message-schema.json"));
    }

    @Test
    @DisplayName("PUT /users/{id} for a non-existent user returns 404")
    void updateUser_nonExistentId_returns404() {
        User payload = User.builder().name("Nobody").email("nobody@example-test.com").gender("male").status("active").build();

        Response response = userClient.updateUser(nonExistentUserId(), payload);

        assertStatus(response, 404);
    }

    @Test
    @DisplayName("DELETE /users/{id} for a non-existent user returns 404")
    void deleteUser_nonExistentId_returns404() {
        Response response = userClient.deleteUser(nonExistentUserId());

        assertStatus(response, 404);
    }

    @Test
    @DisplayName("Deleting an already-deleted user returns 404, same as an id that never existed")
    void deleteUser_alreadyDeleted_returns404() {
        User existing = userClient.createUserAndGet(TestDataFactory.randomUser());
        assertStatus(userClient.deleteUser(existing.getId()), 204);

        Response secondDelete = userClient.deleteUser(existing.getId());

        assertStatus(secondDelete, 404);
    }
}
