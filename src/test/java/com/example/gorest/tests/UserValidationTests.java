package com.example.gorest.tests;

import com.example.gorest.model.User;
import com.example.gorest.util.TestDataFactory;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static com.example.gorest.util.ResponseAssertions.assertHasValidationErrorForField;
import static com.example.gorest.util.ResponseAssertions.assertStatus;
import static com.example.gorest.util.ResponseAssertions.assertValidationError;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

@Tag("validation")
@DisplayName("Field validation and error handling")
class UserValidationTests extends BaseTest {

    @ParameterizedTest(name = "missing \"{0}\" field returns 422 with a field-level error")
    @ValueSource(strings = {"name", "email", "gender", "status"})
    void createUser_missingRequiredField_returns422(String fieldToOmit) {
        Map<String, Object> payload = TestDataFactory.userMapMissingField(fieldToOmit);

        Response response = userClient.createUser(payload);

        assertStatus(response, 422);
        assertHasValidationErrorForField(response, fieldToOmit);
    }

    @Test
    @DisplayName("Invalid email format returns 422 with a schema-conformant error body")
    void createUser_invalidEmailFormat_returns422() {
        Response response = userClient.createUser(TestDataFactory.userMapWithInvalidEmail());

        assertStatus(response, 422);
        assertValidationError(response, "email", "invalid");
        // Representative check that 422 bodies conform to GoRest's [{field, message}] contract,
        // not just that this specific field/message pair happens to be present.
        response.then().assertThat().body(matchesJsonSchemaInClasspath("schemas/validation-error-schema.json"));
    }

    @Test
    @DisplayName("Invalid gender value returns 422")
    void createUser_invalidGender_returns422() {
        Response response = userClient.createUser(TestDataFactory.userMapWithInvalidGender());

        assertStatus(response, 422);
        assertHasValidationErrorForField(response, "gender");
    }

    @Test
    @DisplayName("Invalid status value returns 422")
    void createUser_invalidStatus_returns422() {
        Response response = userClient.createUser(TestDataFactory.userMapWithInvalidStatus());

        assertStatus(response, 422);
        assertHasValidationErrorForField(response, "status");
    }

    @Test
    @DisplayName("An empty JSON body returns 422 with every required field flagged at once")
    void createUser_emptyBody_returns422WithAllFieldsFlagged() {
        Response response = userClient.createUser(Map.of());

        assertStatus(response, 422);
        assertHasValidationErrorForField(response, "name");
        assertHasValidationErrorForField(response, "email");
        assertHasValidationErrorForField(response, "gender");
        assertHasValidationErrorForField(response, "status");
    }

    @Test
    @DisplayName("A whitespace-only name returns 422, same as a genuinely blank one")
    void createUser_whitespaceOnlyName_returns422() {
        Map<String, Object> payload = TestDataFactory.validUserMap();
        payload.put("name", "   ");

        Response response = userClient.createUser(payload);

        assertStatus(response, 422);
        assertValidationError(response, "name", "blank");
    }

    @Test
    @DisplayName("Creating two users with the same email returns 422 on the second attempt")
    void createUser_duplicateEmail_returns422() {
        Map<String, Object> payload = TestDataFactory.validUserMap();

        Response first = userClient.createUser(payload);
        assertStatus(first, 201);
        trackForCleanup(first.jsonPath().getLong("id"));

        Response second = userClient.createUser(payload);

        assertStatus(second, 422);
        assertValidationError(second, "email", "already been taken");
    }

    /*
     * Every case above exercises validation via POST only. These three prove the same
     * validation engine also runs on PUT/PATCH — a real, previously-unverified gap, since
     * a server could plausibly validate a full create differently from an update.
     */

    @Test
    @DisplayName("PUT with an invalid email format returns 422")
    void updateUser_invalidEmailFormat_returns422() {
        User existing = userClient.createUserAndGet(TestDataFactory.randomUser());
        trackForCleanup(existing.getId());

        Response response = userClient.updateUser(existing.getId(), existing.toBuilder().email("not-a-valid-email").build());

        assertStatus(response, 422);
        assertValidationError(response, "email", "invalid");
    }

    @Test
    @DisplayName("PUT with an invalid gender value returns 422")
    void updateUser_invalidGender_returns422() {
        User existing = userClient.createUserAndGet(TestDataFactory.randomUser());
        trackForCleanup(existing.getId());

        Response response = userClient.updateUser(existing.getId(), existing.toBuilder().gender("alien").build());

        assertStatus(response, 422);
        assertHasValidationErrorForField(response, "gender");
    }

    @Test
    @DisplayName("PATCH with an invalid status value returns 422")
    void patchUser_invalidStatus_returns422() {
        User existing = userClient.createUserAndGet(TestDataFactory.randomUser());
        trackForCleanup(existing.getId());

        Response response = userClient.patchUser(existing.getId(), Map.of("status", "on-vacation"));

        assertStatus(response, 422);
        assertHasValidationErrorForField(response, "status");
    }
}
