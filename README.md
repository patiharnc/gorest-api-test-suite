# GoRest API Test Suite

A REST Assured + JUnit 5 API automation suite for the [GoRest](https://gorest.co.in/public/v2) public `/users` API, built for ATA Bank of Canada's QA Engineer take-home exam.

26 test scenarios across CRUD, authentication, validation, not-found handling, and edge cases — all run against the **live** GoRest API (no mocking).

## How to run

**Prerequisites:** a GoRest account and API token (register at https://gorest.co.in/).

1. Clone the repo and copy the env template:
   ```
   cp .env.example .env
   ```
2. Edit `.env` and set your token:
   ```
   GOREST_API_TOKEN=your_token_here
   ```
3. Run the suite:
   ```
   mvn clean test
   ```
   No local Maven install? Use the bundled wrapper instead — it only needs a JDK 17 on your `PATH`:
   ```
   ./mvnw clean test
   ```

Test output (pass/fail per scenario) prints to the console via Surefire; a full HTML/XML report is written to `target/surefire-reports/`. Request/response bodies are only logged when an assertion fails, so a clean run stays quiet.

`.env` is git-ignored — your token is never committed. CI (see below) sources the same variable from a GitHub Actions secret instead of a file, so no code path differs between local and CI runs.

## Architectural decisions

**Test-only Maven project.** There's no production code here, so everything lives under `src/test/java` rather than splitting `main`/`test` — this matches how real-world API-test repos are usually structured and keeps the `pom.xml` simple.

**Layered package structure:**
```
client/   BaseApiClient (shared RequestSpecification: base URI, auth, fail-only logging)
          UserApiClient (service layer — createUser, getUser, listUsers, updateUser, patchUser, deleteUser)
model/    User (request/response POJO with a builder), ApiError (GoRest's [{field,message}] shape)
config/   ConfigManager (env var → .env resolution for the API token/base URI)
util/     TestDataFactory (Datafaker-driven dynamic data), ResponseAssertions (AssertJ-based helpers)
tests/    BaseTest + 5 test classes, one per concern
```

- **Service-layer pattern.** Tests never call RestAssured's `given()` directly — they call `userClient.createUser(user)`, `userClient.getUser(id)`, etc. `UserApiClient` returns the raw `Response` so each test can assert whatever it needs (status, body, headers, timing), plus one convenience method, `createUserAndGet`, for tests that just need a valid fixture.
- **Two client instances per test (`userClient`, `unauthClient`).** `BaseTest` wires up an authenticated client and a token-less one before each test, which makes 401/404-on-unauth scenarios a one-liner instead of threading a boolean flag through every method.
- **Auto-cleanup of created users.** GoRest's free tier is a *shared public sandbox* — every user created by this suite is visible to everyone else using it. `BaseTest.trackForCleanup(id)` + an `@AfterEach` hook deletes anything a test created (swallowing cleanup failures so they don't mask the real test result). This also keeps tests independent of leftover data from previous runs.
- **Collision-resistant test data.** GoRest requires globally unique emails. `TestDataFactory` combines Datafaker output with a random UUID fragment for every generated email, so parallel exam graders running this suite against the same public API don't collide with each other.
- **Config resolution order: env var → `.env` file.** `ConfigManager` checks `System.getenv()` first, then falls back to a `.env` file via `dotenv-java`. The same test code then works unmodified locally (`.env`) and in CI (GitHub Actions secret injected as an env var) — no `if (isCI)` branching anywhere.
- **Logging tuned for failures, not noise.** RestAssured's `enableLoggingOfRequestAndResponseIfValidationFails()` is wired into `BaseApiClient`, and `UserApiClient` logs method/path/status/duration for every call (INFO on 2xx, WARN with the response body otherwise) via SLF4J/Logback. A green run stays readable; a red run tells you exactly what request failed and why.
- **AssertJ + a small `ResponseAssertions` utility** instead of ad hoc assertions per test — `assertStatus`, `assertUserMatches`, `assertValidationError`, `assertHasValidationErrorForField`, `assertErrorMessage` all read declaratively and give rich failure messages (they print the response body on mismatch).
- **Parameterized tests** (`@ParameterizedTest` + `@ValueSource`) for the "missing required field" cases, so `name`/`email`/`gender`/`status` are each exercised without four near-duplicate test methods.

## Scenarios chosen, and why

| Class | Scenario | Why it matters |
|---|---|---|
| `UserCrudTests` | Create, get, list, list-with-pagination, full update (PUT), partial update (PATCH), delete-then-confirm-404 | The core contract. PUT vs PATCH are tested separately because they have different semantics (full replace vs. partial) that are easy to get wrong; delete is verified by *re-fetching*, not just trusting the 204. |
| `UserAuthTests` | POST with no token (401), POST with a garbage token (401), PUT/DELETE with no token | Along the way, this suite found that unauthenticated `PUT`/`DELETE` returns `404`, not the `401` that `POST` correctly returns. GoRest's docs define 404 as "no resource at this URL, *or it is owned by another token"* — the same 404-hides-existence pattern GitHub/Stripe use to avoid confirming a private resource exists to an unauthorized caller. But `GET /users/{id}` needs no auth and returns full user data to anyone, so there's nothing confidential here for that pattern to protect — this looks like an auth-middleware shortcut rather than deliberate security design. Either way, we assert the real (404) behavior rather than the "textbook" 401. |
| `UserValidationTests` | Missing name/email/gender/status (422, parameterized), invalid email format, invalid gender, invalid status, duplicate email | These are the validation paths most likely to regress silently, and the ones a UI-only test suite would never catch. Duplicate-email is tested by creating the same payload twice in one test, not by assuming a fixed email exists. |
| `UserNotFoundTests` | GET/PUT/DELETE on a non-existent numeric ID | Uses an ID far outside GoRest's real range (900,000,000+) rather than a hardcoded "does this ID happen to be free" guess. |
| `UserEdgeCaseTests` | Unicode/accented name round-trip, JSON-schema validation of the response shape, response-time smoke check, `Content-Type` header check | Unicode handling is a classic encoding bug source. Schema validation catches shape regressions (extra/missing/renamed fields) that field-by-field assertions can miss. The time budget is intentionally generous (15s) — GoRest's free shared sandbox showed response times ranging from ~150ms to ~9.5s in this suite's own runs, so this is a "didn't hang" check, not a performance SLA. |

That's 26 scenarios, well above the 10-scenario minimum — the goal was breadth across CRUD/auth/validation/not-found/edge-cases rather than padding one category.

## What I'd do differently with more time

- **Retry/backoff for the shared sandbox.** GoRest's free tier rate-limits and has variable latency; a `RestAssured` filter that retries once on 429 would make CI runs less prone to transient failure without hiding real bugs.
- **Contract/offline testing.** Add a WireMock-backed test tier that runs against a stubbed GoRest, so schema/contract regressions can be caught without depending on a third-party sandbox's uptime, and so tests could run in an environment with no outbound network access.
- **Allure reporting** for a richer HTML report (step-by-step request/response history per test) instead of relying on Surefire's plain-text output.
- **Parallel test execution** — currently sequential to reduce 429 risk on the shared sandbox; with a dedicated (non-shared) test environment this suite could safely parallelize via JUnit 5's `junit-platform.properties`.
- **Negative-path schema validation** (asserting the *shape* of 422/404 error bodies, not just specific field/message values) to catch error-contract regressions too.
- **Property-based / boundary testing** for field length limits (e.g. extremely long names) — GoRest doesn't document a max length, and I didn't want to guess at asserting behavior I hadn't verified against the real API.

## Assumptions

- "Reliable" was interpreted to include *not polluting the shared public sandbox* — hence the auto-cleanup in `BaseTest`, even though the assignment doesn't ask for it explicitly.
- Where the live API's behavior didn't match the assignment's implied expectations (the PUT/DELETE-without-auth → 404 case above), I tested and documented the real behavior rather than asserting the "expected" one.
