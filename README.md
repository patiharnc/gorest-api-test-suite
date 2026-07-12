# GoRest API Test Suite

REST Assured + JUnit 5 tests for GoRest's public `/users` API ([gorest.co.in](https://gorest.co.in/public/v2)).

42 tests, all run against the live API — no mocks.

## How to run

1. Clone my repo

    ```bash
    git clone https://github.com/patiharnc/gorest-api-test-suite.git
    cd gorest-api-test-suite
    ```

2. Get a free token at [gorest.co.in](https://gorest.co.in/)
3. Copy .env file

    ```bash
    cp .env.example .env
    ```

4. Paste your token replacing `your_token_here`

    ```bash
    GOREST_API_TOKEN=your_token_here
    ```

5. Run test

    ```bash
    mvn clean test
    ```

    (or `./mvnw clean test` if you don't have Maven installed)

Report: `target/surefire-reports/`. Runs automatically on push via GitHub Actions (`.github/workflows/tests.yml`).

Run a subset instead of the whole suite:

- One class: `mvn test -Dtest=UserCrudTests`
- One tag: `mvn test -Dgroups=crud` (tags: `crud`, `auth`, `validation`, `not-found`, `edge-case`)

## Project structure

```text
.
├── pom.xml                        (Maven config — dependencies, Java 17)
├── .env.example                   (token template)
├── .github/workflows/tests.yml    (CI)
└── src/test/
    ├── java/com/example/gorest/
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
- A `@BeforeAll` health check in `BaseTest` fails fast with one clear message if GoRest returns a 5xx or isn't reachable at all — found this necessary the hard way when GoRest itself went down mid-build (a real Cloudflare outage), which without this check produced dozens of confusing scattered failures, including misleading `NullPointerException`s. It deliberately fails the build rather than skipping quietly, so `mvn clean test` never reports success when nothing was actually verified.
- `BaseApiClient` sets a 15s connection/socket timeout on every request. Found this gap during a second GoRest outage that hung instead of erroring — without a timeout, a request can wait on the OS's own TCP timeout (minutes), which defeats the point of failing fast.

## Scenarios

42 cases across 5 classes — CRUD, auth, validation, not-found, and edge cases.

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
| 3 | `PUT`, no token | `404`, not `401` | asserted on purpose, not a mistake — see [Assumptions](#assumptions) |
| 4 | `DELETE`, no token | `404`, not `401`; user still exists after | same as above |

### UserValidationTests (13)

| # | Scenario | Expected | Remarks |
|---|---|---|---|
| 1–4 | Missing `name` / `email` / `gender` / `status` | `422`, field-level error | one parameterized test, 4 runs |
| 5 | Invalid email format | `422` + schema check | schema check proves every 422 body has the same shape, not just this message |
| 6 | Invalid `gender` value | `422` | |
| 7 | Invalid `status` value | `422` | |
| 8 | Whitespace-only name (`"   "`) | `422` "can't be blank" | same rejection as a truly empty name — proves it's not just an empty-string check |
| 9 | Completely empty body (`{}`) | `422`, all 4 fields flagged at once | different from cases 1–4, which omit one field at a time — this confirms every field is independently validated even when none are present |
| 10 | Same email twice | `201` then `422` "already been taken" | |
| 11 | `PUT` with invalid email | `422` | validation on `POST` doesn't guarantee it's also checked on `PUT` |
| 12 | `PUT` with invalid gender | `422` | |
| 13 | `PATCH` with invalid status | `422` | proves a partial update still validates the field it touches |

### UserNotFoundTests (4)

Uses an id far outside GoRest's real range (900,000,000+) instead of guessing at a free one.

| # | Scenario | Expected | Remarks |
|---|---|---|---|
| 1 | `GET` fake id | `404` + schema check | |
| 2 | `PUT` fake id | `404` | |
| 3 | `DELETE` fake id | `404` | |
| 4 | Delete a real user, then delete it again | `204` then `404` | different from case 3 — this is an id that *did* exist, proving delete behaves the same whether the id never existed or just doesn't anymore |

### UserEdgeCaseTests (14)

| # | Scenario | Expected | Remarks |
|---|---|---|---|
| 1 | Unicode/accented name (`"Élodie O'Brïen-张 ❤️"`) | `201`, round-trips exactly | classic spot for encoding bugs |
| 2 | Name at exactly 200 characters | `201` | GoRest doesn't document a max length; found the real limit by testing with `curl` first |
| 3 | Name at 201 characters (one over) | `422` "is too long (maximum is 200 characters)" | pins the exact boundary instead of guessing at it |
| 4 | Email at exactly 200 characters | `201` | same limit applies to email, verified separately rather than assumed |
| 5 | Email at 201 characters (one over) | `422` | |
| 6 | Name with leading/trailing whitespace (`"  John Doe  "`) | `201`, stored **exactly** as sent | GoRest doesn't trim it — a real data-quality gotcha (duplicate-looking records, failed lookups) worth knowing about, not a bug in our test |
| 7 | Mixed-case `gender` (`"Male"`) | `201`, stored as `"male"` | accepted and silently normalized, not rejected |
| 8 | Mixed-case `status` (`"Active"`) | `201`, stored as `"active"` | same normalization behavior as gender |
| 9 | `POST` body with a client-supplied `id` | `201`, server assigns its own id | confirms the server can't be tricked into honoring a caller-chosen id (mass-assignment style check) |
| 10 | Structurally malformed JSON body | `400` "Bad request" | not a 500, not silently accepted — confirms GoRest handles broken input cleanly |
| 11 | Valid JSON sent with `Content-Type: text/plain` | `422`, all 4 fields flagged, same as an empty body | GoRest never attempts to parse it as JSON at all if the header says otherwise |
| 12 | Response shape on create | matches `user-schema.json` | catches field changes plain assertions would miss |
| 13 | Response time on `GET /users` | under 15s | GoRest's free tier is sometimes slow (~9.5s seen in this suite's own runs) — this just checks it doesn't hang, not a performance SLA |
| 14 | `Content-Type` header on `GET /users` | `application/json` | |

## What I'd do differently with more time

**Needs real time to do properly, not a quick add:**

- Concurrency / race-condition testing (e.g. two simultaneous `PATCH` requests on the same user) — needs a controlled environment with predictable latency to trust the result, which GoRest's shared free sandbox doesn't offer

**Out of scope for this exam, but I'd add them for a real ongoing project:**

- Retry/backoff for GoRest's rate limiting and slow responses
- An offline/mocked test tier, so tests don't depend on a third-party API's uptime
- Parallel test execution — skipped to avoid flaking against GoRest's rate limits
- Bulk/volume testing (e.g. creating and cleaning up 100 users) — GoRest has no bulk endpoint, and looping single requests that many times would blow past its rate limit
- Allure or a similar HTML reporter — skipped since it needs extra tooling beyond `mvn clean test`

## Assumptions

- Cleaning up test data isn't required by the assignment, but I did it anyway since GoRest's sandbox is shared publicly
- Unauthenticated `PUT`/`DELETE` return `404`, not `401` like `POST` does. GoRest's docs say 404 also covers "owned by another token" — the same trick GitHub/Stripe use to avoid confirming a private resource exists to someone who shouldn't see it. But `GET /users/{id}` needs no token at all and returns full data to anyone, so there's nothing private here for that trick to protect. Looks more like an auth-middleware shortcut than a real security decision. Either way, I kept the test asserting that real `404` behavior rather than the textbook `401`.
