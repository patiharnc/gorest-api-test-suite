package com.example.gorest.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Maps to the GoRest /users resource. Used both to build request bodies
 * and to deserialize responses, so every field is nullable/settable —
 * a partial User (e.g. only email set) is valid for PATCH requests.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class User {

    private Long id;
    private String name;
    private String email;
    private String gender;
    private String status;

    public User() {
    }

    private User(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.email = builder.email;
        this.gender = builder.gender;
        this.status = builder.status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Returns a pre-populated Builder, so callers can override one field without touching the original fixture. */
    public Builder toBuilder() {
        return builder()
                .id(this.id)
                .name(this.name)
                .email(this.email)
                .gender(this.gender)
                .status(this.status);
    }

    @Override
    public String toString() {
        return "User{id=%s, name='%s', email='%s', gender='%s', status='%s'}"
                .formatted(id, name, email, gender, status);
    }

    public static final class Builder {
        private Long id;
        private String name;
        private String email;
        private String gender;
        private String status;

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder email(String email) {
            this.email = email;
            return this;
        }

        public Builder gender(String gender) {
            this.gender = gender;
            return this;
        }

        public Builder status(String status) {
            this.status = status;
            return this;
        }

        public User build() {
            return new User(this);
        }
    }
}
