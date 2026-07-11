package com.atabank.gorest.util;

import com.atabank.gorest.model.User;
import net.datafaker.Faker;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Generates test data dynamically instead of hard-coded fixtures, so tests don't
 * collide with each other or with other users of the shared public GoRest sandbox.
 * Emails in particular must be globally unique on GoRest, so every generated
 * email carries a random UUID fragment.
 */
public final class TestDataFactory {

    private static final Faker FAKER = new Faker();
    private static final String[] VALID_GENDERS = {"male", "female"};
    private static final String[] VALID_STATUSES = {"active", "inactive"};

    private TestDataFactory() {
    }

    public static User randomUser() {
        return User.builder()
                .name(FAKER.name().fullName())
                .email(randomEmail())
                .gender(randomFrom(VALID_GENDERS))
                .status(randomFrom(VALID_STATUSES))
                .build();
    }

    public static String randomEmail() {
        String uniqueFragment = UUID.randomUUID().toString().substring(0, 10);
        return "qa.%s.%s@example-test.com".formatted(uniqueFragment, FAKER.number().digits(4));
    }

    private static final String LENGTH_PROBE_DOMAIN = "@example-test.com";

    /**
     * A syntactically valid email of exactly {@code totalLength} characters, still carrying
     * a random unique prefix (for boundary tests, where the exact length matters but the
     * value still must not collide with data left over from a previous run).
     */
    public static String emailOfLength(int totalLength) {
        String uniquePrefix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        int localPartLength = totalLength - LENGTH_PROBE_DOMAIN.length();
        String localPart = uniquePrefix + "a".repeat(Math.max(0, localPartLength - uniquePrefix.length()));
        return localPart + LENGTH_PROBE_DOMAIN;
    }

    public static String randomName() {
        return FAKER.name().fullName();
    }

    /** Full valid user payload as a Map, so individual fields can be omitted/corrupted for negative tests. */
    public static Map<String, Object> validUserMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", randomName());
        map.put("email", randomEmail());
        map.put("gender", randomFrom(VALID_GENDERS));
        map.put("status", randomFrom(VALID_STATUSES));
        return map;
    }

    /** Same as {@link #validUserMap()} but with the given field entirely absent from the JSON body. */
    public static Map<String, Object> userMapMissingField(String fieldToOmit) {
        Map<String, Object> map = validUserMap();
        map.remove(fieldToOmit);
        return map;
    }

    public static Map<String, Object> userMapWithInvalidEmail() {
        Map<String, Object> map = validUserMap();
        map.put("email", "not-a-valid-email");
        return map;
    }

    public static Map<String, Object> userMapWithInvalidGender() {
        Map<String, Object> map = validUserMap();
        map.put("gender", "alien");
        return map;
    }

    public static Map<String, Object> userMapWithInvalidStatus() {
        Map<String, Object> map = validUserMap();
        map.put("status", "on-vacation");
        return map;
    }

    private static String randomFrom(String[] values) {
        return values[FAKER.random().nextInt(values.length)];
    }
}
