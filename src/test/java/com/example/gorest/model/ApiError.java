package com.example.gorest.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * GoRest returns validation failures (422) as a JSON array of these,
 * e.g. [{"field":"email","message":"has already been taken"}].
 * Auth failures (401/404) instead return a single {"message": "..."} object,
 * which callers read directly via jsonPath() rather than this class.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ApiError {

    private String field;
    private String message;

    public ApiError() {
    }

    public String getField() {
        return field;
    }

    public void setField(String field) {
        this.field = field;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    @Override
    public String toString() {
        return "ApiError{field='%s', message='%s'}".formatted(field, message);
    }
}
