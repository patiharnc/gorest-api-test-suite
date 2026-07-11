package com.example.gorest.util;

import com.example.gorest.model.ApiError;
import com.example.gorest.model.User;
import io.restassured.response.Response;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Fluent, intention-revealing assertion helpers shared across test classes,
 * so a validation-error check reads the same way in every test file instead
 * of each test re-deriving its own JsonPath lookups.
 */
public final class ResponseAssertions {

    private ResponseAssertions() {
    }

    public static void assertStatus(Response response, int expectedStatus) {
        assertThat(response.statusCode())
                .as("Expected status %d but got %d. Body: %s", expectedStatus, response.statusCode(), response.asString())
                .isEqualTo(expectedStatus);
    }

    /** Compares the fields a client actually sends/receives; ignores server-assigned id unless expected.id is set. */
    public static void assertUserMatches(User actual, User expected) {
        assertThat(actual.getName()).isEqualTo(expected.getName());
        assertThat(actual.getEmail()).isEqualToIgnoringCase(expected.getEmail());
        assertThat(actual.getGender()).isEqualTo(expected.getGender());
        assertThat(actual.getStatus()).isEqualTo(expected.getStatus());
        if (expected.getId() != null) {
            assertThat(actual.getId()).isEqualTo(expected.getId());
        }
    }

    /** Asserts a 422 response's error array contains an entry for the given field whose message contains the fragment. */
    public static void assertValidationError(Response response, String field, String expectedMessageFragment) {
        List<ApiError> errors = List.of(response.as(ApiError[].class));
        assertThat(errors)
                .as("Validation errors: %s", errors)
                .anySatisfy(error -> {
                    assertThat(error.getField()).isEqualTo(field);
                    assertThat(error.getMessage()).containsIgnoringCase(expectedMessageFragment);
                });
    }

    /** Asserts a 422 response's error array contains a non-blank message for the given field, without pinning exact wording. */
    public static void assertHasValidationErrorForField(Response response, String field) {
        List<ApiError> errors = List.of(response.as(ApiError[].class));
        assertThat(errors)
                .as("Validation errors: %s", errors)
                .anySatisfy(error -> {
                    assertThat(error.getField()).isEqualTo(field);
                    assertThat(error.getMessage()).isNotBlank();
                });
    }

    /** Asserts a single {"message": "..."} style error body (used for 401/404 responses). */
    public static void assertErrorMessage(Response response, String expectedMessageFragment) {
        String message = response.jsonPath().getString("message");
        assertThat(message)
                .as("Response body: %s", response.asString())
                .containsIgnoringCase(expectedMessageFragment);
    }
}
