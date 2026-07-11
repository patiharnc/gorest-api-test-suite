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

    // GoRest doesn't document a max length anywhere; verified via curl that 200 chars is
    // accepted and 201 is rejected with "is too long (maximum is 200 characters)" — these
    // two tests pin that exact boundary rather than guessing at it.

    @Test
    @DisplayName("Name at exactly the 200-character limit is accepted")
    void createUser_nameAtMaxLength_returns201() {
        User payload = TestDataFactory.randomUser().toBuilder().name("A".repeat(200)).build();

        Response response = userClient.createUser(payload);
        trackForCleanup(response.jsonPath().getLong("id"));

        assertStatus(response, 201);
    }

    @Test
    @DisplayName("Name one character over the 200-character limit is rejected")
    void createUser_nameOverMaxLength_returns422() {
        User payload = TestDataFactory.randomUser().toBuilder().name("A".repeat(201)).build();

        Response response = userClient.createUser(payload);

        assertStatus(response, 422);
    }

    // Same 200-character limit applies to email (verified via curl), with the same error
    // message pattern as name — worth its own pair since a server could plausibly enforce
    // different limits per field even when the message text looks identical.

    @Test
    @DisplayName("Email at exactly the 200-character limit is accepted")
    void createUser_emailAtMaxLength_returns201() {
        User payload = TestDataFactory.randomUser().toBuilder().email(TestDataFactory.emailOfLength(200)).build();

        Response response = userClient.createUser(payload);
        trackForCleanup(response.jsonPath().getLong("id"));

        assertStatus(response, 201);
    }

    @Test
    @DisplayName("Email one character over the 200-character limit is rejected")
    void createUser_emailOverMaxLength_returns422() {
        User payload = TestDataFactory.randomUser().toBuilder().email(TestDataFactory.emailOfLength(201)).build();

        Response response = userClient.createUser(payload);

        assertStatus(response, 422);
    }

    // Verified via curl: a name that's only whitespace is rejected, but leading/trailing
    // whitespace around a real name is silently accepted and stored exactly as sent — GoRest
    // doesn't trim it. Worth knowing: untrimmed names are a real source of duplicate-looking
    // records and failed lookups downstream.

    @Test
    @DisplayName("Leading and trailing whitespace in a name is accepted and NOT trimmed")
    void createUser_nameWithSurroundingWhitespace_isStoredVerbatim() {
        String paddedName = "  " + TestDataFactory.randomName() + "  ";
        User payload = TestDataFactory.randomUser().toBuilder().name(paddedName).build();

        Response response = userClient.createUser(payload);
        trackForCleanup(response.jsonPath().getLong("id"));

        assertStatus(response, 201);
        assertThat(response.jsonPath().getString("name")).isEqualTo(paddedName);
    }

    // Verified via curl: both gender and status accept mixed-case input ("Male", "Active")
    // and silently normalize it to lowercase in the response, rather than rejecting it.

    @Test
    @DisplayName("Mixed-case gender value is accepted and normalized to lowercase")
    void createUser_mixedCaseGender_isNormalizedToLowercase() {
        User payload = TestDataFactory.randomUser().toBuilder().gender("Male").build();

        Response response = userClient.createUser(payload);
        trackForCleanup(response.jsonPath().getLong("id"));

        assertStatus(response, 201);
        assertThat(response.jsonPath().getString("gender")).isEqualTo("male");
    }

    @Test
    @DisplayName("Mixed-case status value is accepted and normalized to lowercase")
    void createUser_mixedCaseStatus_isNormalizedToLowercase() {
        User payload = TestDataFactory.randomUser().toBuilder().status("Active").build();

        Response response = userClient.createUser(payload);
        trackForCleanup(response.jsonPath().getLong("id"));

        assertStatus(response, 201);
        assertThat(response.jsonPath().getString("status")).isEqualTo("active");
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
