# Testing

## Backend

- JUnit 5 + Mockito + MockMvc for unit/integration tests.
- Run with `mvn test`.
- Test service layer with mocked mappers.
- Test controller layer with `MockMvc` and `@WebMvcTest`.

## Testing Guidelines

- Unit test business logic in service impls.
- Integration test controller endpoints (request → response cycle).
- Mock external dependencies (OSS, Redis, SMS).
- Test exception paths: validation errors, auth failures, not found.
- Follow AAA pattern: Arrange, Act, Assert.

## What to Test

- Service methods (return values, exception conditions)
- Controller endpoints (status codes, response body shape)
- Validation annotations (invalid input → proper error response)
- Permission annotations (unauthorized access → 401/403)

## Coverage Target

- >80% for service and controller layers
- Critical paths (auth, payment, chat) get priority coverage
