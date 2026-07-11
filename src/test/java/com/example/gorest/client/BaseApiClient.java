package com.example.gorest.client;

import com.example.gorest.config.ConfigManager;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.LogConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

/**
 * Builds the base RequestSpecification shared by every service client.
 * Request/response bodies are only logged automatically when an assertion
 * fails (enableLoggingOfRequestAndResponseIfValidationFails), so passing
 * tests stay quiet while failing ones dump full diagnostics.
 */
public class BaseApiClient {

    private final String bearerToken;

    /** @param bearerToken pass null/blank to build an unauthenticated client, e.g. for 401 test scenarios */
    protected BaseApiClient(String bearerToken) {
        this.bearerToken = bearerToken;
    }

    protected RequestSpecification requestSpec() {
        RequestSpecBuilder builder = new RequestSpecBuilder()
                .setBaseUri(ConfigManager.getBaseUri())
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .setConfig(RestAssuredConfig.config()
                        .logConfig(LogConfig.logConfig().enableLoggingOfRequestAndResponseIfValidationFails()));

        if (bearerToken != null && !bearerToken.isBlank()) {
            builder.addHeader("Authorization", "Bearer " + bearerToken);
        }

        return builder.build();
    }
}
