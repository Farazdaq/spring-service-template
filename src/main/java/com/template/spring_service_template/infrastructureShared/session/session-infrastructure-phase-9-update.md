# Session Infrastructure — Phase 9 Update
## Security Integration and Session Lifecycle Hardening

**Project:** `spring-service-template`  
**Package root:** `com.template.spring_service_template`  
**Module:** `infrastructureShared/session`  
**Architecture:** Modular monolith / Service-Oriented Architecture inside one Spring Boot application  
**Phase:** 9 of 10  
**Status:** Design and implementation plan prepared; code integration is pending review of the existing security classes.

---

## 1. Purpose

Phase 9 connects the shared session infrastructure to the existing shared security infrastructure.

The central rule is:

> A JWT with a valid signature is not sufficient to authorize a request when the JWT represents a session-backed login. The associated session must also exist, belong to the authenticated principal, remain active, and not have expired.

JWT and session management solve different problems:

| Mechanism | Responsibility |
|---|---|
| JWT signature and claims validation | Establishes that the token is authentic and meets token validation rules |
| Session record | Establishes whether the login session is still active |
| Session context | Makes the validated session available during the current request |
| Authorization | Determines whether the authenticated principal may perform a particular operation |

Session validation does not replace authorization.

## 2. Phase 9 scope

| Step | Feature | Expected result |
|---|---|---|
| 9.1 | JWT `sid` integration | Each session-backed access token carries its associated session ID |
| 9.2 | Session-backed authentication | Requests with missing, expired, revoked, or unknown sessions are rejected |
| 9.3 | Principal validation | JWT subject and principal type/tenant are checked against the session |
| 9.4 | Owner-scoped operations | A principal can only inspect or revoke sessions it owns, subject to administrative permissions |
| 9.5 | Atomic lifecycle transitions | Activity updates cannot accidentally reactivate or overwrite a revoked session |
| 9.6 | Concurrent session limits | Simultaneous logins cannot casually bypass the configured maximum |
| 9.7 | Client/service-account policy | Session requirements are explicit for each authentication type |
| 9.8 | Security integration tests | Authentication and session lifecycle behavior is verified |

The implementation must be adapted to the actual existing `TokenClaims`, token issuer, `SecurityFilterChain`, and session classes. Method names and constructors must not be guessed.

## 3. Target authentication flow

```text
LOGIN
  |
  v
Identity module validates credentials
  |
  v
SessionService.create(principal, metadata)
  |
  +--> Session persisted in MySQL
  |
  v
JWT issuer creates access token with:
  - sub: principal identifier
  - sid: session identifier
  - exp: token expiration
  - other existing claims
  |
  v
CLIENT sends Bearer token
  |
  v
Spring Security validates JWT signature and claims
  |
  v
SessionContextFilter runs after JWT authentication
  |
  v
Read sid from authenticated JWT
  |
  v
Load and validate session
  |
  +--> Session missing / expired / revoked / principal mismatch
  |       |
  |       v
  |     HTTP 401
  |
  +--> Session valid
          |
          v
      Set SessionContext for this request
          |
          v
      Continue to authorization and controller
          |
          v
      Clear ThreadLocal in finally block
```

## 4. Step 9.1 — JWT `sid` integration

### Objective

Associate a session-backed access token with the session created during login.

The token should contain a session identifier claim, conventionally named `sid`.

Example conceptual JWT payload:

```json
{
  "sub": "user-123",
  "sid": "ses_example-session-id",
  "iat": 1796472000,
  "exp": 1796475600
}
```

This is an illustrative payload, not a replacement for the project's existing token claim model.

### Required behavior

1. The identity/login workflow creates a session.
2. The session service returns the persisted session.
3. The token issuer receives the session ID.
4. The JWT contains `sid`.
5. The JWT subject identifies the same principal stored in the session.
6. Token expiration must not exceed the session's permitted lifetime.

Do not put raw refresh tokens, access tokens, passwords, or secrets into the session table or JWT claims.

### Integration point

Update the existing token claims model and token issuance service. Preserve the project's existing claim names, constructor design, signing algorithm, issuer, audience, and expiration policy.

## 5. Step 9.2 — Session-backed authentication

The existing `SessionContextFilter` and `DefaultSessionContextResolver` are intended to resolve the `sid` claim after Spring Security has authenticated the JWT.

For a session-backed token, the resolver must reject the request if:

- `sid` is missing;
- the session does not exist;
- the session is revoked;
- the session is idle-expired;
- the session is absolutely expired;
- the session principal does not match the JWT principal;
- the tenant or principal type does not match, where those values are part of the authentication model.

A failed session validation should result in an authentication failure (HTTP 401), not an authorization success.

### Token policy

Do not blindly require `sid` for every possible token. Define token classes explicitly:

| Authentication type | Session policy |
|---|---|
| Interactive user access token | Normally requires a session |
| API client token | Depends on the client's lifecycle model |
| Service-account token | May use a separate credential/token lifecycle |
| Public/anonymous request | No authenticated session |

The policy must be enforced from trusted token/client configuration, not from a user-controlled request parameter.

## 6. Step 9.3 — Principal validation

At minimum, compare:

- JWT subject (`sub`) with `SessionPrincipal.principalId()`;
- principal type with the authenticated principal type, when available;
- tenant identifier with the authenticated tenant, when tenant isolation is enabled.

Do not assume `Authentication.getName()` always contains every principal attribute. Inspect the project's actual `UserPrincipal`, `ClientPrincipal`, JWT converter, and authorization context before implementing these comparisons.

A mismatch must fail closed.

## 7. Step 9.4 — Owner-scoped session operations

### Problem

An API such as:

```java
sessionService.revoke(sessionId);
```

does not express who is requesting the revocation. If exposed directly to a user-facing endpoint, it can create an insecure direct object reference (IDOR) vulnerability.

### Required design

Provide an owner-scoped operation or enforce ownership in an application service before performing the state transition.

Conceptual API:

```java
void revokeOwnedSession(String sessionId, SessionPrincipal owner);
```

The store lookup and ownership check should account for:

- principal ID;
- principal type;
- tenant ID, including correct handling of `null` tenant IDs.

An administrator operation that can revoke another principal's session must be separate and protected by explicit administrative authorization.

Do not expose unrestricted session-store operations directly to controllers.

## 8. Step 9.5 — Atomic lifecycle transitions

### Problem

A race can occur when one request records activity while another revokes the same session.

Without concurrency protection, a stale activity update could overwrite a newer revoked state.

### Required protection

Choose and implement a concurrency strategy compatible with the actual persistence code:

1. **Optimistic locking:** add a JPA `@Version` field and handle optimistic-lock conflicts.
2. **Conditional database updates:** update only when the current database status is still `ACTIVE`.
3. **Pessimistic locking:** lock the relevant session row for critical transitions where appropriate.

The chosen approach must ensure that:

- activity updates never change `REVOKED` back to `ACTIVE`;
- an expired session is never renewed;
- revocation wins over a stale activity update;
- concurrent state transitions have deterministic outcomes.

Do not rely only on checking a previously loaded Java object. The database transition must be protected against concurrent writes.

## 9. Step 9.6 — Concurrent session limits

The existing application-level maximum-session check can race:

```text
Login request A checks active sessions: 4
Login request B checks active sessions: 4
Request A creates session 5
Request B creates session 6
```

If the configured maximum is 5, both requests may pass the check.

### Required hardening

Use a database coordination strategy. Possible approaches include:

- lock a stable principal/account row before counting and creating a session;
- maintain a principal-level session counter with transactional updates;
- use a database-backed lock keyed by principal and tenant.

A simple `synchronized` block is insufficient in a multi-instance deployment.

The selected approach must be tested using concurrent login attempts. Do not claim strict enforcement until the database transaction and locking behavior are verified.

## 10. Step 9.7 — Client and service-account policy

Interactive user sessions and machine credentials have different lifecycles.

Define the policy explicitly:

- User login sessions normally use `sid` and support logout/revocation.
- API clients may use client credentials, API keys, or client-specific sessions.
- Service accounts may need credential rotation and token revocation without browser/device session metadata.
- Anonymous requests do not require a session.

Do not force all authentication types into `SessionPrincipalType.USER`. Use the existing principal model and authentication architecture.

## 11. Step 9.8 — Integration tests

The following behaviors should be covered by automated tests.

| Test | Expected result |
|---|---|
| Valid JWT and active session | Request proceeds |
| Valid JWT but unknown `sid` | HTTP 401 |
| Valid JWT but revoked session | HTTP 401 |
| Valid JWT but idle-expired session | HTTP 401 |
| Valid JWT but absolutely expired session | HTTP 401 |
| JWT subject differs from session principal | HTTP 401 |
| Tenant differs from session tenant | Authentication rejected |
| User revokes their own session | Session becomes revoked |
| User tries to revoke another user's session | Rejected |
| Activity update races with revocation | Session remains revoked |
| Concurrent logins exceed configured maximum | Limit is enforced according to the chosen database strategy |
| Token type does not require interactive session | Handled according to explicit token policy |

Use the project's existing test stack and database strategy. Prefer integration tests against the real persistence behavior for locking and transaction-sensitive cases.

## 12. Existing files to inspect before coding

The following source files are required to implement this phase accurately:

```text
infrastructureShared/
├── security/
│   ├── token/
│   │   └── TokenClaims.java
│   ├── [existing JWT issuer / token generation service]
│   └── [existing SecurityFilterChain configuration]
│
└── session/
    ├── application/
    │   └── DefaultSessionService.java
    ├── resolver/
    │   ├── DefaultSessionContextResolver.java
    │   └── SessionContextFilter.java
    ├── contract/
    │   ├── SessionService.java
    │   └── SessionStore.java
    └── provider/
        └── mysql/
            ├── entity/
            │   └── SessionEntity.java
            └── repository/
                └── SessionJpaRepository.java
```

The exact security package paths may differ. Use the actual project paths.

## 13. Compile and test checkpoints

Before implementing Phase 9, run:

```powershell
.\mvnw.cmd clean compile
```

After each implementation step, run:

```powershell
.\mvnw.cmd clean compile
```

When the integration is complete, run:

```powershell
.\mvnw.cmd test
```

Then run the application and verify the authentication flow with:

1. a newly issued session-backed JWT;
2. a request using that token;
3. logout/revocation;
4. a second request using the same token.

The second request must fail after revocation, even if the JWT itself has not yet reached its `exp` time.

Compilation and runtime success must be confirmed by the actual Maven output and integration tests.

## 14. Security and production considerations

- Use HTTPS for all bearer-token traffic.
- Never log complete JWTs, refresh tokens, passwords, or signing secrets.
- Treat IP address and user-agent as untrusted metadata.
- Resolve client IP only through correctly configured trusted proxies.
- Keep session IDs unpredictable and sufficiently random.
- Ensure session lookups and revocation are tenant-aware.
- Clear request-scoped `ThreadLocal` context in a `finally` block.
- Do not assume `ThreadLocal` context propagates to asynchronous jobs.
- Pass correlation and tenant context explicitly to background jobs.
- If Redis caching is introduced, revocation must invalidate or bypass stale cached session state.
- In a multi-instance deployment, use database-backed coordination for session limits and scheduled cleanup.
- Keep session authorization separate from role/permission checks.

## 15. Phase 9 completion criteria

Phase 9 is complete only when:

- [ ] Session-backed JWTs contain the correct `sid`.
- [ ] The existing Spring Security chain invokes session validation after JWT authentication.
- [ ] Invalid or revoked sessions are rejected.
- [ ] JWT principal and session principal are checked consistently.
- [ ] User-facing session operations enforce ownership.
- [ ] Concurrent lifecycle transitions cannot reactivate revoked sessions.
- [ ] Session limits use a cross-instance-safe strategy if strict enforcement is required.
- [ ] User, client, and service-account session policies are explicit.
- [ ] Integration tests cover successful and failed authentication paths.
- [ ] Maven compilation and tests pass.

## 16. What remains — Phase 10

Phase 10 is the final phase:

**Testing, final integration, documentation, and production readiness.**

It will consolidate the shared session module, verify configuration and database schema, review operational behavior, document usage from business modules, and record any remaining limitations.

---

## Important implementation status

This document records the Phase 9 design and implementation requirements. It does **not** claim that Phase 9 code has already been implemented, compiled, or tested.

The next coding step is to inspect the existing `TokenClaims`, JWT issuer, `SecurityFilterChain`, and session resolver/service files, then implement Step 9.1 against those actual APIs.
