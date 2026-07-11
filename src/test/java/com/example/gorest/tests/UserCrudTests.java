package com.example.gorest.tests;

import com.example.gorest.model.User;
import com.example.gorest.util.TestDataFactory;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static com.example.gorest.util.ResponseAssertions.assertStatus;
import static com.example.gorest.util.ResponseAssertions.assertUserMatches;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("crud")
@DisplayName("User CRUD operations")
class UserCrudTests extends BaseTest {

    @Test
    @DisplayName("POST /users with valid data creates a user and echoes the submitted fields")
    void createUser_withValidData_returns201AndPersistedUser() {
        User newUser = TestDataFactory.randomUser();

        Response response = userClient.createUser(newUser);
        trackForCleanup(response.jsonPath().getLong("id"));

        assertStatus(response, 201);
        User created = response.as(User.class);
        assertThat(created.getId()).isNotNull();
        assertUserMatches(created, newUser);
    }

    @Test
    @DisplayName("GET /users/{id} after creation returns the same user")
    void getUser_afterCreate_returnsMatchingUser() {
        User created = userClient.createUserAndGet(TestDataFactory.randomUser());
        trackForCleanup(created.getId());

        Response response = userClient.getUser(created.getId());

        assertStatus(response, 200);
        assertUserMatches(response.as(User.class), created);
    }

    @Test
    @DisplayName("GET /users returns a non-empty list with pagination metadata")
    void listUsers_returns200AndNonEmptyList() {
        Response response = userClient.listUsers(Map.of());

        assertStatus(response, 200);
        List<User> users = response.jsonPath().getList(".", User.class);
        assertThat(users).isNotEmpty();
        assertThat(response.header("X-Pagination-Total")).isNotBlank();
    }

    @Test
    @DisplayName("GET /users?page=2 returns a different page than page=1")
    void listUsers_withPageParam_returnsPaginatedResults() {
        Response page1 = userClient.listUsers(Map.of("page", 1));
        Response page2 = userClient.listUsers(Map.of("page", 2));

        assertStatus(page1, 200);
        assertStatus(page2, 200);
        assertThat(page1.header("X-Pagination-Page")).isEqualTo("1");
        assertThat(page2.header("X-Pagination-Page")).isEqualTo("2");

        List<Long> page1Ids = page1.jsonPath().getList("id", Long.class);
        List<Long> page2Ids = page2.jsonPath().getList("id", Long.class);
        assertThat(page1Ids).doesNotContainAnyElementsOf(page2Ids);
    }

    @Test
    @DisplayName("PUT /users/{id} fully replaces the user and the change persists")
    void updateUser_fullUpdate_persistsChanges() {
        User created = userClient.createUserAndGet(TestDataFactory.randomUser());
        trackForCleanup(created.getId());

        User updatedPayload = created.toBuilder()
                .name(TestDataFactory.randomName())
                .status("inactive")
                .build();

        Response updateResponse = userClient.updateUser(created.getId(), updatedPayload);
        assertStatus(updateResponse, 200);

        Response refetched = userClient.getUser(created.getId());
        User persisted = refetched.as(User.class);
        assertThat(persisted.getName()).isEqualTo(updatedPayload.getName());
        assertThat(persisted.getStatus()).isEqualTo("inactive");
    }

    @Test
    @DisplayName("PATCH /users/{id} changes only the targeted field")
    void patchUser_partialUpdate_onlyChangesTargetField() {
        User created = userClient.createUserAndGet(TestDataFactory.randomUser());
        trackForCleanup(created.getId());
        String newStatus = "active".equals(created.getStatus()) ? "inactive" : "active";

        Response patchResponse = userClient.patchUser(created.getId(), Map.of("status", newStatus));

        assertStatus(patchResponse, 200);
        User patched = patchResponse.as(User.class);
        assertThat(patched.getStatus()).isEqualTo(newStatus);
        assertThat(patched.getName()).isEqualTo(created.getName());
        assertThat(patched.getEmail()).isEqualToIgnoringCase(created.getEmail());
        assertThat(patched.getGender()).isEqualTo(created.getGender());
    }

    @Test
    @DisplayName("DELETE /users/{id} removes the user; a subsequent GET returns 404")
    void deleteUser_thenGet_returns404() {
        User created = userClient.createUserAndGet(TestDataFactory.randomUser());

        Response deleteResponse = userClient.deleteUser(created.getId());
        assertStatus(deleteResponse, 204);

        Response getResponse = userClient.getUser(created.getId());
        assertStatus(getResponse, 404);
    }
}
