package com.atabank.gorest.tests;

import com.atabank.gorest.model.User;
import com.atabank.gorest.util.TestDataFactory;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static com.atabank.gorest.util.ResponseAssertions.assertStatus;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("edge-case")
@DisplayName("Edge cases and non-functional checks")
class UserEdgeCaseTests extends BaseTest {

    @Test
    @DisplayName("Unicode and accented characters in the name round-trip exactly")
    void createUser_unicodeName_isPreservedExactly() {
        String unicodeName = "Élodie O'Brïen-张 ❤️";
        User payload = User.builder()
                .name(unicodeName)
                .email(TestDataFactory.randomEmail())
                .gender("female")
                .status("active")
                .build();

        Response createResponse = userClient.createUser(payload);
        trackForCleanup(createResponse.jsonPath().getLong("id"));
        assertStatus(createResponse, 201);

        Long id = createResponse.jsonPath().getLong("id");
        Response getResponse = userClient.getUser(id);

        assertThat(getResponse.jsonPath().getString("name")).isEqualTo(unicodeName);
    }

    @Test
    @DisplayName("Created user response matches the documented GoRest user schema")
    void createUser_responseMatchesJsonSchema() {
        Response response = userClient.createUser(TestDataFactory.randomUser());
        trackForCleanup(response.jsonPath().getLong("id"));

        assertStatus(response, 201);
        response.then().assertThat().body(matchesJsonSchemaInClasspath("schemas/user-schema.json"));
    }

    @Test
    @DisplayName("GET /users responds within an acceptable time budget")
    void listUsers_respondsWithinTimeBudget() {
        Response response = userClient.listUsers(Map.of());

        assertStatus(response, 200);
        // GoRest's free shared sandbox has high, unpredictable latency (observed up to ~9s
        // under load in this suite's own run), so this is a generous "didn't hang" smoke
        // check rather than a tight performance SLA.
        assertThat(response.time()).isLessThan(15_000);
    }

    @Test
    @DisplayName("Responses declare a JSON content type")
    void getUsers_returnsJsonContentType() {
        Response response = userClient.listUsers(Map.of());

        assertThat(response.contentType()).containsIgnoringCase("application/json");
    }
}
