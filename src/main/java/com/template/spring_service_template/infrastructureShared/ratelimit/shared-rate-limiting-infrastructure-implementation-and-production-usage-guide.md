# Shared Rate-Limiting Infrastructure
## Implementation, Architecture, Testing, and Production Usage Guide

**Module:** `infrastructureShared/ratelimit`  
**Project:** `spring-service-template`  
**Architecture:** Modular monolith / service-oriented application (not microservices)  
**Implementation approach:** Redis-backed distributed token bucket with an HTTP servlet filter

---

## 1. Purpose

The shared rate-limiting module protects application endpoints from excessive request volume.

It provides one reusable implementation that application services can use without each service implementing its own counters, Redis operations, HTTP response handling, or identity extraction.

Typical use cases include:

- Restricting login attempts by source IP.
- Restricting password-reset requests.
- Limiting public API traffic by IP address.
- Limiting authenticated API traffic by user.
- Applying client-level limits to integrations.
- Applying tenant-level limits in a multi-tenant application.

Rate limiting is an availability and abuse-control mechanism. It is not a replacement for authentication, authorization, input validation, bot detection, or business-level fraud controls.

---

## 2. Mental model: the token bucket

The implementation uses a token bucket.

Imagine a bucket that can hold a maximum number of tokens:

- Each request consumes one token.
- The bucket cannot hold more than its configured capacity.
- Tokens are replenished over time.
- If a request arrives while at least one token is available, it is allowed.
- If no token is available, the request is rejected with HTTP `429 Too Many Requests`.

Example policy:

```properties
platform.ratelimit.policies.login.capacity=5
platform.ratelimit.policies.login.refill-tokens=5
platform.ratelimit.policies.login.refill-period=1m
```

This creates a bucket with a capacity of five tokens and a refill rate of five tokens per minute.

The bucket is not a strict fixed one-minute counter. It is a continuously replenished token bucket. The exact burst and refill behavior is therefore different from a fixed-window counter.

### Why a token bucket?

A fixed-window counter can create boundary bursts: a client may consume its full allowance immediately before a window ends and again immediately after the next window begins.

A token bucket allows controlled bursts while replenishing capacity over time. It is useful for general API protection and configurable endpoint policies.

---

## 3. Architecture and request flow

The HTTP request flow is:

```text
HTTP request
    |
    v
RateLimitFilter
    |
    v
RateLimitRuleMatcher
    |  Selects policy and identity type from route rules
    v
RateLimitKeyResolver
    |  Resolves IP / USER / CLIENT / TENANT identity
    v
RateLimitService
    |
    v
DefaultRateLimitService
    |  Loads and validates configured policy
    v
RateLimitStore contract
    |
    v
RedisRateLimitStore
    |
    v
Redis Lua script
       Atomically reads, refills, consumes, and stores tokens
    |
    v
RateLimitDecision
    |
    +---- allowed ----> Continue servlet filter chain
    |
    +---- rejected ---> HTTP 429 response
```

### Responsibilities

| Component | Responsibility |
|---|---|
| `RateLimitProperties` | Binds application configuration |
| `RateLimitConfiguration` | Enables rate-limit configuration properties |
| `RateLimitPolicy` | Represents a validated token-bucket policy |
| `RateLimitKeyType` | Defines `IP`, `USER`, `CLIENT`, and `TENANT` identity types |
| `RateLimitKey` | Identifies a policy bucket and its identity |
| `RateLimitDecision` | Represents whether a request is allowed and the available limit information |
| `RateLimitRuleMatch` | Represents the selected policy and identity type for a request |
| `RateLimitStore` | Provider-independent storage contract |
| `RateLimitService` | Application-facing rate-limit contract |
| `DefaultRateLimitService` | Resolves configured policies and applies fail-open/fail-closed behavior |
| `RateLimitLuaScript` | Performs the token-bucket operation atomically in Redis |
| `RedisRateLimitStore` | Executes the Lua script and maps its result |
| `TrustedProxyMatcher` | Checks whether a proxy address is trusted |
| `RateLimitKeyResolver` | Resolves the identity used to isolate a client's bucket |
| `RateLimitRuleMatcher` | Matches the HTTP path and method to a configured rule |
| `RateLimitFilter` | Applies the decision to an HTTP request |
| `RateLimitFilterConfiguration` | Registers the filter in the servlet filter chain |

---

## 4. Package structure

The module is organized around contracts, application logic, provider implementation, configuration, and HTTP integration.

```text
infrastructureShared/
└── ratelimit/
    ├── config/
    │   ├── RateLimitConfiguration.java
    │   └── RateLimitProperties.java
    │
    ├── model/
    │   ├── RateLimitPolicy.java
    │   ├── RateLimitKey.java
    │   ├── RateLimitKeyType.java
    │   ├── RateLimitDecision.java
    │   └── RateLimitRuleMatch.java
    │
    ├── contract/
    │   ├── RateLimitStore.java
    │   └── RateLimitService.java
    │
    ├── exception/
    │   ├── RateLimitConfigurationException.java
    │   ├── RateLimitProviderException.java
    │   └── RateLimitIdentityNotFoundException.java
    │
    ├── application/
    │   └── DefaultRateLimitService.java
    │
    ├── provider/
    │   └── redis/
    │       ├── RedisRateLimitStore.java
    │       └── RateLimitLuaScript.java
    │
    ├── key/
    │   ├── RateLimitKeyResolver.java
    │   └── TrustedProxyMatcher.java
    │
    └── web/
        ├── RateLimitFilter.java
        ├── RateLimitFilterConfiguration.java
        └── RateLimitRuleMatcher.java
```

The exact set of files in your project should remain the source of truth. This guide describes the implementation developed in this project; it does not imply that every optional hardening feature listed later has already been implemented.

---

## 5. Configuration

The module is configured through `application.properties` or the deployment environment's externalized configuration.

### 5.1 Global configuration

```properties
platform.ratelimit.enabled=true
platform.ratelimit.key-prefix=spring_service_template:ratelimit:
platform.ratelimit.default-policy=default
platform.ratelimit.fail-open=false
```

| Property | Meaning |
|---|---|
| `enabled` | Enables or disables rate limiting |
| `key-prefix` | Namespace prefix for Redis keys |
| `default-policy` | Policy used when no route-specific rule matches |
| `fail-open` | Controls behavior when the rate-limit provider fails |

**Fail closed (`false`):** If Redis cannot perform the rate-limit operation, the request is not silently allowed. This is safer for sensitive endpoints, but a Redis outage can affect API availability.

**Fail open (`true`):** If the Redis provider fails, the application allows the request. This improves availability but temporarily removes rate-limit protection during the failure.

Choose this setting deliberately. It is a security-versus-availability decision, not merely a performance option.

### 5.2 Policy configuration

```properties
# General API traffic
platform.ratelimit.policies.default.enabled=true
platform.ratelimit.policies.default.capacity=100
platform.ratelimit.policies.default.refill-tokens=100
platform.ratelimit.policies.default.refill-period=1m

# Login
platform.ratelimit.policies.login.enabled=true
platform.ratelimit.policies.login.capacity=5
platform.ratelimit.policies.login.refill-tokens=5
platform.ratelimit.policies.login.refill-period=1m

# Password reset
platform.ratelimit.policies.password-reset.enabled=true
platform.ratelimit.policies.password-reset.capacity=3
platform.ratelimit.policies.password-reset.refill-tokens=3
platform.ratelimit.policies.password-reset.refill-period=5m
```

Each policy defines:

- `enabled`: whether this policy is active.
- `capacity`: maximum number of tokens in the bucket.
- `refill-tokens`: number of tokens replenished during the refill period.
- `refill-period`: duration over which those tokens are replenished.

Use positive values. The policy model validates its values before the store is called.

### 5.3 Route rules

```properties
# Login attempts are limited per IP address.
platform.ratelimit.rules[0].path-pattern=/api/auth/login
platform.ratelimit.rules[0].methods[0]=POST
platform.ratelimit.rules[0].policy=login
platform.ratelimit.rules[0].key-type=IP

# Password reset attempts are limited per IP address.
platform.ratelimit.rules[1].path-pattern=/api/auth/password-reset
platform.ratelimit.rules[1].methods[0]=POST
platform.ratelimit.rules[1].policy=password-reset
platform.ratelimit.rules[1].key-type=IP

# Product reads are limited per IP address.
platform.ratelimit.rules[2].path-pattern=/api/products/**
platform.ratelimit.rules[2].methods[0]=GET
platform.ratelimit.rules[2].policy=default
platform.ratelimit.rules[2].key-type=IP

# Profile requests are limited per authenticated user.
platform.ratelimit.rules[3].path-pattern=/api/profile/**
platform.ratelimit.rules[3].policy=default
platform.ratelimit.rules[3].key-type=USER
```

The route matcher uses the configured path pattern and optional HTTP methods to select a policy. If no route-specific rule matches, it uses the configured default policy with the default identity behavior implemented by the matcher.

Keep route patterns aligned with the actual controller mappings and servlet context path behavior.

### 5.4 Forwarded headers and trusted proxies

```properties
platform.ratelimit.use-forwarded-headers=false

# Example only: configure the real proxy addresses for your deployment.
# platform.ratelimit.trusted-proxies[0]=127.0.0.1
# platform.ratelimit.trusted-proxies[1]=10.0.0.0/8
```

Do not enable forwarded-header processing simply because a request contains `X-Forwarded-For`.

A client can forge that header unless the application trusts the immediate network peer and validates the proxy chain. Enable this option only when:

1. The application is actually behind a known reverse proxy or load balancer.
2. The proxy addresses or CIDR ranges are correctly configured.
3. The proxy overwrites or sanitizes forwarded headers rather than blindly passing client-supplied values.
4. The application is not directly reachable through an untrusted path that bypasses the proxy.

When forwarded headers are disabled, the resolver should use the servlet request's remote address.

---

## 6. Redis behavior and distributed consistency

### 6.1 Why Redis?

An in-memory counter belongs to one JVM. If the application runs on three instances, each instance would maintain a different counter:

```text
Instance A: 5 tokens
Instance B: 5 tokens
Instance C: 5 tokens
```

A client could potentially receive more requests by reaching different instances.

Redis provides a shared store:

```text
                  Load balancer
                 /      |      \
                v       v       v
          App A       App B    App C
                \       |       /
                 \      |      /
                    Redis
             Shared rate-limit state
```

All application instances use the same Redis bucket key for the same policy and identity.

### 6.2 Why Lua?

The rate-limit operation must be atomic. The logical operation includes:

1. Read the current token count.
2. Determine elapsed time.
3. Refill tokens.
4. Check whether a token is available.
5. Consume a token if allowed.
6. Save the new state.
7. Set key expiration.

If these operations were separate Redis commands, two concurrent requests could read the same balance and both consume the same token.

The Lua script executes the operation atomically on Redis. The implementation also uses Redis server time so application-instance clock differences do not decide refill calculations.

### 6.3 Redis key isolation

The key is namespaced by the configured prefix and policy/identity information. The identity is hashed before it is incorporated into the key.

Conceptually:

```text
spring_service_template:ratelimit:
    <policy>:
    <identity-type>:
    <identity-hash>
```

This isolates buckets by policy and identity without putting raw user identifiers or IP addresses directly into the Redis key.

The exact key format is determined by `RedisRateLimitStore`; preserve that implementation consistently when operating or inspecting Redis.

### 6.4 Redis persistence and availability

Rate-limit state is operational state, not a permanent business record. Redis key expiration allows inactive buckets to disappear.

Production Redis should still be configured with suitable memory limits, eviction policy, persistence/replication expectations, network access restrictions, authentication, TLS where appropriate, monitoring, and backup/recovery procedures.

Be aware that a Redis restart or loss of rate-limit keys can reset active buckets. Decide whether that reset behavior is acceptable for each protected endpoint.

---

## 7. HTTP behavior

### 7.1 Allowed request

If the decision allows the request:

- The filter adds rate-limit headers when the decision contains a meaningful limit.
- The request continues through the remaining servlet filter chain.
- The controller handles the request normally.

The implementation sets headers such as:

```http
RateLimit-Limit: 100
RateLimit-Remaining: 99
RateLimit-Reset: 60
```

The reset value is expressed in seconds by the current filter implementation.

### 7.2 Rejected request

When the token bucket is empty, the filter stops the chain and responds with HTTP `429`.

Example:

```http
HTTP/1.1 429 Too Many Requests
Content-Type: application/json
Retry-After: 12
Cache-Control: no-store
```

Example response body:

```json
{
  "status": 429,
  "error": "Too Many Requests",
  "message": "Rate limit exceeded. Please try again later.",
  "retryAfter": 12
}
```

`Retry-After` is expressed in seconds. The filter rounds positive durations up to whole seconds and uses a minimum of one second for a rejected request.

### 7.3 Identity cannot be resolved

For a rule requiring a user, client, or tenant identity, the resolver must be able to obtain that identity. The current filter handles `RateLimitIdentityNotFoundException` by returning HTTP `401`.

This is a deliberate fail-safe behavior: it avoids putting unrelated anonymous requests into one shared bucket.

However, confirm that this matches the intended endpoint behavior. An IP-based public endpoint should not require an authenticated user identity.

---

## 8. Using the module in other application services

The purpose of `infrastructureShared` is to make the capability reusable across application modules without duplicating implementation.

### 8.1 Normal HTTP endpoints: configuration-only usage

For ordinary HTTP endpoints, a service generally does not need to call `RateLimitService` from its controller.

The shared filter applies the configured route policy automatically.

For example, an authentication module can be protected by:

```properties
platform.ratelimit.policies.login.capacity=5
platform.ratelimit.policies.login.refill-tokens=5
platform.ratelimit.policies.login.refill-period=1m

platform.ratelimit.rules[0].path-pattern=/api/auth/login
platform.ratelimit.rules[0].methods[0]=POST
platform.ratelimit.rules[0].policy=login
platform.ratelimit.rules[0].key-type=IP
```

The authentication controller does not need custom Redis code or a counter.

A product module can have a different policy:

```properties
platform.ratelimit.policies.product-read.capacity=120
platform.ratelimit.policies.product-read.refill-tokens=120
platform.ratelimit.policies.product-read.refill-period=1m

platform.ratelimit.rules[1].path-pattern=/api/products/**
platform.ratelimit.rules[1].methods[0]=GET
platform.ratelimit.rules[1].policy=product-read
platform.ratelimit.rules[1].key-type=IP
```

### 8.2 Programmatic usage: application service

For a non-HTTP operation or a business-specific limit, inject the `RateLimitService` contract.

Example:

```java
package com.template.spring_service_template.modules.reports.application;

import com.template.spring_service_template.infrastructureShared.ratelimit.contract.RateLimitService;
import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitDecision;
import com.template.spring_service_template.infrastructureShared.ratelimit.model.RateLimitKeyType;

import org.springframework.stereotype.Service;

@Service
public class ReportExportService {

    private final RateLimitService rateLimitService;

    public ReportExportService(RateLimitService rateLimitService) {
        this.rateLimitService = rateLimitService;
    }

    public void requestExport(String userId) {

        RateLimitDecision decision = rateLimitService.check(
                "report-export",
                RateLimitKeyType.USER,
                userId
        );

        if (!decision.allowed()) {
            throw new IllegalStateException(
                    "Report export limit exceeded"
            );
        }

        // Continue with the report export operation.
    }
}
```

Add the corresponding policy:

```properties
platform.ratelimit.policies.report-export.enabled=true
platform.ratelimit.policies.report-export.capacity=3
platform.ratelimit.policies.report-export.refill-tokens=3
platform.ratelimit.policies.report-export.refill-period=10m
```

This example demonstrates the service contract. Adapt the exception to the application's established API/business exception model. If this operation is called from an HTTP request, translate the business rejection to an appropriate response through the application's exception handling conventions.

**Important:** This example calls the service directly. It does not automatically add the filter's HTTP headers or JSON `429` response. Those behaviors belong to the HTTP filter.

### 8.3 Identity selection

Use the identity type that represents the resource being protected:

| Identity type | Suitable use |
|---|---|
| `IP` | Public endpoints, login, anonymous traffic |
| `USER` | Per-account limits after authentication |
| `CLIENT` | API integrations and machine clients |
| `TENANT` | Tenant-wide quotas in multi-tenant applications |

Do not accept an identity value supplied by an untrusted request body or query parameter as proof of identity. For authenticated limits, obtain the identifier from the trusted security context or a server-validated principal.

For tenant limits, use the application's validated tenant context. Do not trust an arbitrary `tenantId` supplied by the caller.

### 8.4 Avoid duplicate limits

If a route is already limited by `RateLimitFilter`, do not add a second programmatic check for the same policy unless two distinct limits are intentional.

For example, an endpoint may intentionally have:

- A per-IP abuse limit at the HTTP boundary.
- A separate per-user business quota inside the application service.

Those are different protections. Document them separately so developers understand why both exist.

---

## 9. Integration tests and verification

The module should be verified at several levels. A successful compile does not prove Redis atomicity, filter ordering, route matching, or the actual HTTP response.

### 9.1 Build verification

Run:

```powershell
.\mvnw.cmd clean compile
```

Then:

```powershell
.\mvnw.cmd test
```

Resolve compilation and test failures before proceeding to runtime tests.

### 9.2 Verify Redis is available

If Redis is running in Docker:

```powershell
docker ps
```

Check the Redis container logs:

```powershell
docker logs redis-cache
```

If the container has a different name, use the name shown by `docker ps`.

Confirm that the application can connect to the configured Redis host and port. A local application normally uses `localhost:6379` when the container publishes that port to the host.

### 9.3 Verify the application starts

Run:

```powershell
.\mvnw.cmd spring-boot:run
```

Confirm:

- The application starts without bean-creation errors.
- `RateLimitFilter` is registered once.
- `RateLimitService` has an implementation.
- Redis connectivity is available.
- The configured policies bind successfully.

If startup fails, inspect the first root-cause exception, not only the final Spring Boot failure message.

### 9.4 Test an IP-based route

Use a route that actually exists in the application. The following is an example only:

```http
POST /api/auth/login
```

Configure a small policy temporarily:

```properties
platform.ratelimit.policies.login.capacity=2
platform.ratelimit.policies.login.refill-tokens=2
platform.ratelimit.policies.login.refill-period=1m
```

Send three requests from the same client IP in quick succession.

Expected behavior:

| Request | Expected rate-limit behavior |
|---|---|
| 1 | Allowed by rate limiter |
| 2 | Allowed by rate limiter |
| 3 | Rejected with HTTP 429 |

The first two requests can still receive an application-level authentication or validation error. That does not mean the rate limiter rejected them. The important distinction is that the third request should be rejected by the rate limiter.

Check the response headers and body for the 429 response.

### 9.5 Verify bucket isolation

Test that different identities have independent buckets.

For example:

1. Send requests from IP address A until its bucket is exhausted.
2. Send a request from IP address B.
3. Confirm that B is not rejected because A exhausted its bucket.

For a `USER` policy, authenticate as two different users and verify that their buckets are independent.

For a `TENANT` policy, verify that users within the same tenant share the intended tenant bucket, while a different tenant uses a different bucket.

### 9.6 Verify refill behavior

After exhausting a bucket:

1. Record the `Retry-After` value.
2. Wait for the expected refill interval.
3. Send another request.
4. Confirm that the bucket has replenished according to the configured token-bucket rate.

Do not expect a fixed-window reset. Tokens replenish proportionally over time in a token bucket.

### 9.7 Verify route matching

Test:

- Exact path matching.
- Wildcard path matching such as `/api/products/**`.
- Method-specific rules.
- A request that does not match any explicit rule.
- Overlapping rules, ensuring the selected rule follows the matcher's specificity behavior.

If a route unexpectedly uses the default policy, inspect the request URI, servlet context path handling, HTTP method, and configured path pattern.

### 9.8 Verify fail-open and fail-closed behavior

Test these modes in a non-production environment by making the Redis provider unavailable.

**Fail closed:**

```properties
platform.ratelimit.fail-open=false
```

Expected: provider failure is not silently converted into an allowed decision. Verify the application's actual exception-to-HTTP handling.

**Fail open:**

```properties
platform.ratelimit.fail-open=true
```

Expected: a Redis provider failure is converted into an unlimited/allowed decision by the application service, according to the implemented fail-open behavior.

Do not test this by disrupting a production Redis deployment.

### 9.9 Verify filter ordering and security context

The filter is registered after Spring Security's servlet filter proxy so that authenticated identity information can be available for `USER`, `CLIENT`, and `TENANT` rules.

Verify this in the running application:

- An authenticated user rule resolves the expected user.
- An anonymous request to a user-limited route does not accidentally share an empty identity bucket.
- IP-based public rules work without requiring authentication.
- The filter is not registered twice, for example once as a servlet filter bean and again inside the Spring Security chain.

The current registration uses a servlet `FilterRegistrationBean`. If the security architecture later moves this filter into `SecurityFilterChain`, disable the servlet registration to prevent duplicate execution.

### 9.10 Suggested automated test coverage

Create tests under:

```text
src/test/java/com/template/spring_service_template/infrastructureShared/ratelimit/
```

Suggested test groups:

| Test class | What it verifies |
|---|---|
| `RateLimitPolicyTest` | Policy validation and invalid values |
| `RateLimitRuleMatcherTest` | Exact paths, wildcards, methods, default rule |
| `TrustedProxyMatcherTest` | Trusted IP and CIDR matching |
| `RateLimitKeyResolverTest` | IP, user, client, tenant resolution and missing identity |
| `DefaultRateLimitServiceTest` | Policy lookup, disabled policy, fail-open/fail-closed |
| `RedisRateLimitStoreIntegrationTest` | Real Redis consumption, refill, isolation, concurrency |
| `RateLimitFilterTest` | Allowed request, identity failure, 429 body and headers |
| `RateLimitFilterIntegrationTest` | End-to-end request behavior through the actual servlet/security chain |

Use unit tests with mocks for policy matching and application behavior. Use a real Redis instance for Redis integration tests; a mock cannot prove Lua execution, Redis atomicity, or actual TTL behavior.

### 9.11 Concurrency test

A critical property of the implementation is that simultaneous requests must not consume the same token more than once.

For a bucket with a capacity of `N` and no refill during the test:

1. Start more than `N` concurrent requests using the same policy and identity.
2. Wait for all operations to complete.
3. Count allowed and rejected decisions.
4. Confirm that no more than `N` requests were allowed from the initial bucket.

Run this against real Redis. Use a controlled test environment and account for refill timing.

---

## 10. Production deployment guidance

### 10.1 Externalize configuration

Do not hard-code production policies into Java classes.

Use deployment-specific configuration, environment variables, or a centralized configuration system. Keep secrets and Redis credentials outside source control.

The examples in this document are starting points, not universal production limits. Select values using endpoint sensitivity, normal traffic patterns, expected bursts, and business requirements.

### 10.2 Redis topology

For a production deployment:

- Use a managed Redis service or a properly operated Redis deployment.
- Restrict network access to application instances.
- Enable authentication and TLS where supported and appropriate.
- Monitor memory, CPU, latency, connections, rejected commands, and availability.
- Choose persistence and failover settings based on the acceptable impact of losing rate-limit state.
- Ensure every application instance uses the same logical Redis store and compatible key prefix.
- Do not allow unrelated applications to share the same prefix without an explicit namespace design.

If Redis Cluster is introduced, verify that the Lua script and key access pattern are compatible with the cluster's key-slot requirements. Test the exact Redis topology before deployment.

### 10.3 Reverse proxy configuration

The rate limiter can only distinguish client IPs correctly if the network path is understood.

- Configure trusted proxy addresses precisely.
- Ensure the edge proxy removes or overwrites client-supplied forwarding headers.
- Do not trust all private networks by default.
- Prevent direct public access to application instances if the design assumes traffic must pass through the proxy.
- Test IPv4 and IPv6 behavior if both are accepted in production.

### 10.4 Choose policy values by endpoint

Examples of policy categories:

| Endpoint category | Typical policy strategy |
|---|---|
| Login | Strict per-IP limit; consider additional per-account abuse controls |
| Password reset | Strict per-IP limit and separate account-level abuse controls |
| Public read API | Higher per-IP allowance |
| Expensive report/export | Low per-user or per-tenant allowance |
| External integration API | Per-client quota |
| Tenant-wide operation | Per-tenant quota |

Avoid using one global limit for every endpoint. A read-only catalog request and a password-reset request have different risk and resource profiles.

### 10.5 Observability

Monitor at least:

- Allowed requests.
- Rejected requests (HTTP 429).
- Rate-limit provider failures.
- Fail-open decisions.
- Identity-resolution failures.
- Redis operation latency and errors.
- Rejections grouped by policy, without logging sensitive raw identities.

Useful metrics include counters such as:

```text
platform_ratelimit_allowed_total
platform_ratelimit_rejected_total
platform_ratelimit_provider_errors_total
platform_ratelimit_fail_open_total
platform_ratelimit_identity_errors_total
```

These are suggested metric names, not claims that the current module already publishes them. Add them through the project's established Micrometer/Actuator metrics conventions.

Do not use raw IP addresses, user IDs, client IDs, or tenant IDs as metric labels. That creates high-cardinality metrics and may expose personal or sensitive identifiers.

### 10.6 Logging

Log provider failures and operational events at suitable levels. Avoid logging:

- Access tokens.
- Authorization headers.
- Raw session identifiers.
- Sensitive user or tenant information.
- Full request bodies.

For troubleshooting, use the existing correlation/request ID infrastructure where available.

### 10.7 Error handling

The current filter writes a simple JSON body for HTTP 429 and uses `sendError(401, ...)` when identity resolution fails.

For a mature production API, consider aligning these responses with the application's standard error response format, such as a shared API error DTO or `ProblemDetail`, while retaining the HTTP status and `Retry-After` semantics.

Ensure exception handling does not accidentally turn a fail-closed Redis provider failure into a successful request.

---

## 11. Security and design considerations

### 11.1 Rate limiting is not authentication

An IP limit does not prove who the caller is. A user limit does not prove the user is authorized to access a resource.

Always retain authentication and authorization checks.

### 11.2 IP address limitations

Many legitimate users can share one public IP behind a corporate network, carrier-grade NAT, or mobile provider. An overly strict IP limit can block unrelated users.

For sensitive authentication endpoints, consider combining carefully designed IP and account-level controls. Account-level controls must avoid creating an easy denial-of-service mechanism against a victim's account.

### 11.3 User and tenant identity

The identity must come from a validated security context. Tenant identity must come from a trusted tenant-resolution mechanism.

The described resolver reads supported identity information from the authenticated principal/token claims. If the application has a dedicated tenant context provider, consider integrating it after verifying its actual contract and lifecycle.

### 11.4 Fail-open trade-off

Fail-open improves availability during Redis failures but disables protection for the duration of those failures. Fail-closed preserves the protection boundary but can make Redis availability part of API availability.

For high-risk endpoints, a fail-closed policy may be appropriate. For lower-risk read traffic, an explicit fail-open decision may be acceptable. Make the choice per operational risk, not by convenience.

### 11.5 Multiple limits

A request may need more than one independent limit, such as:

- Per-IP abuse protection.
- Per-user product quota.
- Per-tenant subscription quota.

The current route matcher selects one rule/policy for a request. It does not automatically enforce multiple simultaneous policies for one request. Supporting multiple policies requires a deliberate extension to the rule model, matcher, filter, and service flow.

### 11.6 Distributed quotas are not billing records

Rate-limit counters are ephemeral operational controls. Do not use them as the authoritative source for billing, subscription usage, audit history, or financial metering. Those require durable domain records and transactionally correct accounting.

---

## 12. Current implementation boundaries and recommended future hardening

The implementation delivered in this project establishes the shared token-bucket foundation and HTTP integration. Before treating it as a complete enterprise production control, review these boundaries:

1. **Multiple rules per request:** the current matcher selects one matching rule. It does not combine several limits.
2. **Identity resolution:** verify the actual authentication and tenant-context integration in this project. Do not assume every token type has the same claims.
3. **Anonymous handling:** test anonymous authentication explicitly for user/client/tenant rules.
4. **Filter placement:** verify the filter executes once and after the required authentication processing.
5. **Error response consistency:** consider using the application's standard error-response format.
6. **Metrics:** add Micrometer counters and timers if they are not already present.
7. **Redis Cluster:** validate Lua and key-slot behavior before using Redis Cluster.
8. **Policy changes:** document whether changing capacity/refill values takes effect immediately for existing buckets and test the behavior.
9. **Concurrency:** verify token consumption with real Redis under concurrent load.
10. **Proxy chain:** test the trusted-proxy algorithm against the exact reverse-proxy topology.
11. **Operational fallback:** document the expected behavior during Redis outage, failover, restart, or state loss.
12. **Abuse controls:** combine rate limiting with monitoring, account protections, CAPTCHA or other controls where justified.

Do not describe the module as production-certified merely because it compiles. Production readiness requires the integration, security, load, failure-mode, and operational tests above.

---

## 13. Example: adding a new protected endpoint

Suppose a new service exposes:

```text
POST /api/reports/export
```

You want to allow each authenticated user three export requests every ten minutes.

### Step 1: Add a policy

```properties
platform.ratelimit.policies.report-export.enabled=true
platform.ratelimit.policies.report-export.capacity=3
platform.ratelimit.policies.report-export.refill-tokens=3
platform.ratelimit.policies.report-export.refill-period=10m
```

### Step 2: Add a route rule

```properties
platform.ratelimit.rules[4].path-pattern=/api/reports/export
platform.ratelimit.rules[4].methods[0]=POST
platform.ratelimit.rules[4].policy=report-export
platform.ratelimit.rules[4].key-type=USER
```

### Step 3: Ensure authentication runs first

The endpoint must authenticate the caller before the rate-limit filter tries to resolve the user identity.

### Step 4: Test two users

- User A makes three requests: the rate limiter allows the requests while tokens are available.
- User A makes another request before sufficient refill: the rate limiter rejects it.
- User B makes a request: User B has a separate bucket and is not blocked by User A's usage.

### Step 5: Observe the response

When User A exceeds the limit, the HTTP response is `429` and includes `Retry-After`.

No Redis code is added to the reports module. The shared infrastructure owns the storage and token-bucket algorithm.

---

## 14. Operational checklist

Before enabling the module in production, verify each item:

- [ ] Application compiles and automated tests pass.
- [ ] Redis connectivity and credentials are configured securely.
- [ ] All application instances use the same intended Redis namespace.
- [ ] Route patterns and HTTP methods match actual endpoints.
- [ ] Policy values are reviewed against real traffic and endpoint risk.
- [ ] IP-based rules work through the real proxy topology.
- [ ] Forwarded headers are disabled unless trusted proxies are configured.
- [ ] User/client/tenant identity resolution is tested with real authentication.
- [ ] Anonymous requests cannot share an unintended empty identity bucket.
- [ ] The filter is registered exactly once and in the correct order.
- [ ] HTTP 429 and `Retry-After` behavior are verified.
- [ ] Redis outage behavior is tested for both fail-open and fail-closed modes.
- [ ] Concurrent token consumption is tested against real Redis.
- [ ] Metrics and alerts are configured.
- [ ] Logs do not expose raw identities or credentials.
- [ ] Redis restart/failover and rate-limit state reset behavior are understood.
- [ ] The team knows how to disable or adjust a policy through deployment configuration.

---

## 15. Summary

The shared rate-limiting module separates responsibilities:

- **Configuration** defines policies and route rules.
- **Rule matching** decides which policy applies.
- **Identity resolution** decides whose bucket is being consumed.
- **Application service** validates the policy and applies provider failure behavior.
- **Redis provider** stores distributed token-bucket state.
- **Lua** makes each token-bucket operation atomic.
- **HTTP filter** continues allowed requests and rejects exhausted buckets with HTTP 429.

For most application modules, usage is configuration-only. The service layer can inject `RateLimitService` when a non-HTTP or business-specific operation needs an explicit rate-limit check.

The central architectural benefit is that authentication, product, reports, integrations, and other modules can share one rate-limiting mechanism without duplicating Redis logic or coupling their business code to the Redis provider.
