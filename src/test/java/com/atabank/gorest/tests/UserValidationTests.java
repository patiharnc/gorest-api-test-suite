package com.atabank.gorest.tests;

import com.atabank.gorest.util.TestDataFactory;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static com.atabank.gorest.util.ResponseAssertions.assertHasValidationErrorForField;
import static com.atabank.gorest.util.ResponseAssertions.assertStatus;
import static com.atabank.gorest.util.ResponseAssertions.assertValidationError;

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
    @DisplayName("Invalid email format returns 422")
    void createUser_invalidEmailFormat_returns422() {
        Response response = userClient.createUser(TestDataFactory.userMapWithInvalidEmail());

        assertStatus(response, 422);
        assertValidationError(response, "email", "invalid");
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
}
