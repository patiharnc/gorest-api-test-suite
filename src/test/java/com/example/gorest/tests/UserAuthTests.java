package com.example.gorest.tests;

import com.example.gorest.client.UserApiClient;
import com.example.gorest.model.User;
import com.example.gorest.util.TestDataFactory;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static com.example.gorest.util.ResponseAssertions.assertErrorMessage;
import static com.example.gorest.util.ResponseAssertions.assertStatus;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("auth")
@DisplayName("Authentication and authorization")
class UserAuthTests extends BaseTest {

    @Test
    @DisplayName("POST /users with no Authorization header returns 401")
    void createUser_withoutAuthHeader_returns401() {
        Response response = unauthClient.createUser(TestDataFactory.randomUser());

        assertStatus(response, 401);
        assertErrorMessage(response, "Authentication failed");
    }

    @Test
    @DisplayName("POST /users with a garbage bearer token returns 401")
    void createUser_withInvalidToken_returns401() {
        UserApiClient invalidTokenClient = new UserApiClient("this-is-not-a-real-token");

        Response response = invalidTokenClient.createUser(TestDataFactory.randomUser());

        assertStatus(response, 401);
        assertErrorMessage(response, "Invalid Token");
    }

    /*
     * Verified against the live API: unauthenticated PUT/DELETE returns 404, not 401
     * (unlike POST, which correctly 401s). GoRest's docs define 404 as "no resource at
     * this URL, or it is owned by another token" — the same 404-hides-existence pattern
     * GitHub/Stripe use for private resources. But GET /users/{id} needs no auth and
     * returns full data to anyone, so there's nothing confidential here for that pattern
     * to protect — this looks like an auth-middleware shortcut, not a security control.
     * We assert the real (404) behavior rather than the "textbook" 401.
     */
    @Test
    @DisplayName("PUT /users/{id} with no Authorization header returns 404, not 401 (documented API quirk)")
    void updateUser_withoutAuthHeader_returns404() {
        User existing = userClient.createUserAndGet(TestDataFactory.randomUser());
        trackForCleanup(existing.getId());

        Response response = unauthClient.updateUser(existing.getId(), existing.toBuilder().name("Should Not Apply").build());

        assertStatus(response, 404);
        // Prove the update really didn't apply despite the attempt.
        Response getResponse = userClient.getUser(existing.getId());
        assertThat(getResponse.jsonPath().getString("name")).isEqualTo(existing.getName());
    }

    @Test
    @DisplayName("DELETE /users/{id} with no Authorization header returns 404, not 401 (documented API quirk)")
    void deleteUser_withoutAuthHeader_returns404() {
        User existing = userClient.createUserAndGet(TestDataFactory.randomUser());
        trackForCleanup(existing.getId());

        Response response = unauthClient.deleteUser(existing.getId());

        assertStatus(response, 404);
        // Prove the user really wasn't deleted despite the attempt.
        Response getResponse = userClient.getUser(existing.getId());
        assertStatus(getResponse, 200);
    }
}
