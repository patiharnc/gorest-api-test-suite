# GoRest API Test Suite

REST Assured + JUnit 5 tests for GoRest's public `/users` API ([gorest.co.in](https://gorest.co.in/public/v2)). Take-home exam for ATA Bank of Canada's QA Engineer role.

29 tests, all run against the live API — no mocks.

## How to run

1. Get a free token at [gorest.co.in](https://gorest.co.in/)
2. `cp .env.example .env` and paste your token in
3. `mvn clean test` (or `./mvnw clean test` if you don't have Maven installed)

Report: `target/surefire-reports/`. Runs automatically on push via GitHub Actions (`.github/workflows/tests.yml`).

## Project structure

```text
.
├── pom.xml                        (Maven config — dependencies, Java 17)
├── .env.example                   (token template)
├── .github/workflows/tests.yml    (CI)
└── src/test/
    ├── java/com/atabank/gorest/
    │   ├── client/
    │   │   ├── BaseApiClient.java      (base request setup — base URL, auth header, logging)
    │   │   └── UserApiClient.java      (every HTTP call for /users — create, get, list, update, patch, delete)
    │   ├── model/
    │   │   ├── User.java                (user object + builder)
    │   │   └── ApiError.java            (shape of a validation error)
    │   ├── config/
    │   │   └── ConfigManager.java       (reads the token from an env var, or .env)
    │   ├── util/
    │   │   ├── TestDataFactory.java     (random test data — names, emails)
    │   │   └── ResponseAssertions.java  (reusable assertions)
    │   └── tests/
    │       ├── BaseTest.java             (shared setup + auto cleanup)
    │       ├── UserCrudTests.java
    │       ├── UserAuthTests.java
    │       ├── UserValidationTests.java
    │       ├── UserNotFoundTests.java
    │       └── UserEdgeCaseTests.java
    └── resources/
        ├── logback-test.xml             (log config)
        └── schemas/                     (JSON schemas used to check response shape)
```

## Design decisions

- Tests never touch REST Assured directly — they go through `UserApiClient`. If the API changes, I change one file, not every test.
- `BaseTest` sets up two clients before each test — one with a token, one without — so auth tests don't need a boolean flag threaded through everything.
- Every user a test creates gets deleted afterward (`BaseTest` cleanup). GoRest's sandbox is public and shared with everyone else using a free token, so leaving junk behind isn't OK.
- Names and emails are randomly generated each run (`TestDataFactory`), since GoRest requires unique emails and I don't want my tests colliding with someone else's.
- The token is read from an env var first, `.env` second, so the same code works locally and in CI without changes.
- Full request/response details only get logged when a test fails, so a passing run stays readable.
- 422 and 404 bodies are checked against a JSON schema, not just specific fields — so a shape change on the error path breaks the suite too, not just the happy path.

## Scenarios

29 cases across 5 classes — CRUD, auth, validation, not-found, and edge cases. More than the 10 required, aiming for breadth over padding one category.

### UserCrudTests (7)

| # | Scenario | Expected | Remarks |
|---|---|---|---|
| 1 | Create user, valid data | `201`, response matches what was sent | |
| 2 | Get user right after creating it | `200`, matches the created user | |
| 3 | List users | `200`, non-empty, pagination header present | |
| 4 | List `page=1` vs `page=2` | Both `200`, different sets of ids | proves paging actually changes the result, not just accepts the param |
| 5 | Full update (`PUT`) | `200`, re-fetch confirms it saved | don't trust the write response alone — verify it actually persisted |
| 6 | Partial update (`PATCH`), only `status` | `200`, only `status` changes | `PUT` and `PATCH` have different semantics, worth testing separately |
| 7 | Delete, then `GET` again | `204` then `404` | proves the delete actually deleted it |

### UserAuthTests (4)

| # | Scenario | Expected | Remarks |
|---|---|---|---|
| 1 | `POST`, no token | `401` "Authentication failed" | |
| 2 | `POST`, garbage token | `401` "Invalid Token" | |
| 3 | `PUT`, no token | `404`, not `401` | found by testing, not assumed — see note below |
| 4 | `DELETE`, no token | `404`, not `401`; user still exists after | same as above |

Cases 3–4: unauthenticated `PUT`/`DELETE` return `404`, not `401` like `POST` does. GoRest's docs say 404 also covers "owned by another token" — the same trick GitHub/Stripe use to avoid confirming a private resource exists to someone who shouldn't see it. But `GET /users/{id}` needs no token at all and returns full data to anyone, so there's nothing private here for that trick to protect. Looks more like an auth-middleware shortcut than a real security decision. Either way, I asserted what it actually does, not what I expected.

### UserValidationTests (11)

| # | Scenario | Expected | Remarks |
|---|---|---|---|
| 1–4 | Missing `name` / `email` / `gender` / `status` | `422`, field-level error | one parameterized test, 4 runs |
| 5 | Invalid email format | `422` + schema check | schema check proves every 422 body has the same shape, not just this message |
| 6 | Invalid `gender` value | `422` | |
| 7 | Invalid `status` value | `422` | |
| 8 | Same email twice | `201` then `422` "already been taken" | |
| 9 | `PUT` with invalid email | `422` | validation on `POST` doesn't guarantee it's also checked on `PUT` |
| 10 | `PUT` with invalid gender | `422` | |
| 11 | `PATCH` with invalid status | `422` | proves a partial update still validates the field it touches |

### UserNotFoundTests (3)

Uses an id far outside GoRest's real range (900,000,000+) instead of guessing at a free one.

| # | Scenario | Expected | Remarks |
|---|---|---|---|
| 1 | `GET` fake id | `404` + schema check | |
| 2 | `PUT` fake id | `404` | |
| 3 | `DELETE` fake id | `404` | |

### UserEdgeCaseTests (4)

| # | Scenario | Expected | Remarks |
|---|---|---|---|
| 1 | Unicode/accented name (`"Élodie O'Brïen-张 ❤️"`) | `201`, round-trips exactly | classic spot for encoding bugs |
| 2 | Response shape on create | matches `user-schema.json` | catches field changes plain assertions would miss |
| 3 | Response time on `GET /users` | under 15s | GoRest's free tier is sometimes slow (~9.5s seen in this suite's own runs) — this just checks it doesn't hang, not a performance SLA |
| 4 | `Content-Type` header on `GET /users` | `application/json` | |

## What I'd do differently with more time

- Retry logic for GoRest's rate limiting and slow responses
- An offline/mocked version of these tests, so they don't depend on a third-party API being up
- Allure or similar for a nicer report than plain Surefire output
- Run tests in parallel — currently sequential to avoid hitting GoRest's rate limit
- Boundary tests for field length limits — GoRest doesn't document a max, didn't want to guess at behavior I hadn't verified
- A couple of OWASP-style checks, e.g. can a `POST` body set its own `id`, what happens with a malformed JSON body

## Assumptions

- Cleaning up test data isn't required by the assignment, but I did it anyway since GoRest's sandbox is shared publicly
- Where GoRest's real behavior didn't match what I expected — the `PUT`/`DELETE`-without-auth returning `404` instead of `401` — I tested it and asserted the real behavior instead of what I assumed
