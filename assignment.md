# API Automation Exam

## Context

You are responsible for improving automated API coverage for a team that is preparing a release. The current suite validates basic flows but misses important validation and reliability checks.
Your task is to design and implement an API test suite that is reliable, maintainable, and well-structured.

## Your Task

    • Design and implement API tests using 
    • Java (17+ recommended)
    • REST Assured
    • JUnit 5 (preferred) or equivalent test framework
    • Use the provided API: https://gorest.co.in/public/v2 
    • Minimum coverage
    • At least 10 scenarios covering CRUD operations, error handling, and edge cases
    • Your implementation must include:
    • Reusable API client or service layer
    • Request and response model handling
    • Assertion helpers/utilities
    • Dynamic test data generation
    • Useful logging for failures

## API Setup

1. Register at `https://gorest.co.in/` to get your free API token
2. Store token in .env file: GOREST_API_TOKEN=your_token_here
3. Never commit credentials to Git (use .gitignore)
**Available Endpoints:**
    • GET /users - List users
    • GET /users/{id} - Get user details
    • POST /users - Create new user
    • PUT /users/{id} - Update user
    • DELETE /users/{id} - Delete user
**Authentication:** Bearer token required for POST, PUT, DELETE operations

## What We're Evaluating

    • Can you identify critical API test scenarios without being told exactly what to test?
    • How do you structure API test code for reusability?
    • What do you validate in API responses (status codes, schema, data)?
    • Do you test error scenarios and edge cases?
    • How do you handle authentication and test data management?
    • Does your code demonstrate strong API testing skills?

## What to Submit

1. Git repository (GitHub - public)
2. README.md that includes:
    • How to run your tests
    • Your architectural decisions and why you made them
    • What scenarios you chose to test and why
    • Anything you'd do differently with more time
3. Working tests that we can run with minimal setup

We should be able to:

    ```
    git clone <your-repo>
    cd <your-project>
    mvn clean test
    ```

Questions: If something is unclear, make a reasonable assumption and document it in your README.