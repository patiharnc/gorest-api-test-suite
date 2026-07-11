package com.example.gorest.client;

import com.example.gorest.model.User;
import io.restassured.response.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * Reusable service layer for the /users resource. Tests call these methods
 * instead of building RestAssured requests inline, so every scenario shares
 * the same base spec, auth handling, and call logging.
 *
 * Returns raw {@link Response} objects (not asserted) so tests remain free
 * to assert whatever they need — status code, body, headers, timing, etc.
 */
public class UserApiClient extends BaseApiClient {

    private static final Logger log = LoggerFactory.getLogger(UserApiClient.class);
    private static final String USERS_PATH = "/users";

    public UserApiClient(String bearerToken) {
        super(bearerToken);
    }

    /**
     * Accepts a POJO or a raw Map so negative tests can send deliberately malformed
     * payloads (e.g. a field omitted entirely, or holding an invalid type) that a
     * strongly-typed User object couldn't represent.
     */
    public Response createUser(Object body) {
        return call("POST", USERS_PATH, () -> given().spec(requestSpec())
                .body(body)
                .when()
                .post(USERS_PATH));
    }

    /** Convenience for tests that just need a valid persisted fixture, not the raw Response. */
    public User createUserAndGet(User user) {
        return createUser(user).then().extract().as(User.class);
    }

    /** Sends the given text as-is, bypassing JSON serialization — for structurally malformed body tests. */
    public Response createUserWithRawBody(String rawBody) {
        return call("POST", USERS_PATH, () -> given().spec(requestSpec())
                .body(rawBody)
                .when()
                .post(USERS_PATH));
    }

    /** Sends already-serialized JSON text under a different Content-Type header. */
    public Response createUserWithContentType(String rawJsonBody, String contentType) {
        return call("POST", USERS_PATH, () -> given().spec(requestSpec())
                .contentType(contentType)
                .body(rawJsonBody)
                .when()
                .post(USERS_PATH));
    }

    public Response getUser(long id) {
        String path = USERS_PATH + "/" + id;
        return call("GET", path, () -> given().spec(requestSpec())
                .when()
                .get(path));
    }

    public Response listUsers(Map<String, Object> queryParams) {
        return call("GET", USERS_PATH, () -> given().spec(requestSpec())
                .queryParams(queryParams)
                .when()
                .get(USERS_PATH));
    }

    public Response updateUser(long id, User user) {
        String path = USERS_PATH + "/" + id;
        return call("PUT", path, () -> given().spec(requestSpec())
                .body(user)
                .when()
                .put(path));
    }

    public Response patchUser(long id, Map<String, Object> partialFields) {
        String path = USERS_PATH + "/" + id;
        return call("PATCH", path, () -> given().spec(requestSpec())
                .body(partialFields)
                .when()
                .patch(path));
    }

    public Response deleteUser(long id) {
        String path = USERS_PATH + "/" + id;
        return call("DELETE", path, () -> given().spec(requestSpec())
                .when()
                .delete(path));
    }

    private Response call(String method, String path, java.util.function.Supplier<Response> request) {
        long start = System.currentTimeMillis();
        Response response = request.get();
        long durationMs = System.currentTimeMillis() - start;

        int status = response.statusCode();
        if (status >= 200 && status < 300) {
            log.info("{} {} -> {} ({} ms)", method, path, status, durationMs);
        } else {
            log.warn("{} {} -> {} ({} ms) body={}", method, path, status, durationMs, response.asString());
        }
        return response;
    }
}
