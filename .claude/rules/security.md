# Security

## Authentication

- Custom JWT auth (not Spring Security). `LoginInterceptor` validates JWT on every request.
- `AuthService` issues access + refresh token pair. Refresh tokens rotate on use.
- `ThreadLocalUtil` stores current user claims for request-scoped access.
- Tokens blacklisted in Redis on logout. Expired/blacklisted tokens rejected.
- `SecurityConfig` permits all paths — auth is entirely interceptor-based.

## Authorization

- `@RequirePermission` annotation on controller methods checked by `PermissionAspect`.
- `@RequireAdmin` for admin-only endpoints.
- `PermissionService` resolves user roles and permissions.

## Data Protection

- Passwords hashed with BCrypt (via `BCryptUtil`, Spring Security Crypto).
- Sensitive word filtering via `SensitiveFilterService` (DFA algorithm).
- Rate limiting via `RateLimitService` (Redis-based).
- IP-based login security via `LoginSecurityService`.
- CORS configured in `CorsConfig`.

## Frontend Security

- JWT stored in Pinia token store (memory, not localStorage).
- `requests.js` interceptor auto-refreshes on 401, preventing token leakage.
- User input sanitized before rendering.
