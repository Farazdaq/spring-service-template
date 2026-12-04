# Shared Security Platform --- 14-Phase Architecture and Usage Guide

**Project:** `spring-service-template`\
**Package root:** `com.template.spring_service_template`\
**Target architecture:** Service-oriented architecture (SOA) implemented
as a modular monolith today, with reusable security capabilities for
independently deployable services later.

> **Implementation-status note:** This guide documents the 14-phase
> design and the code structure developed during the project. It does
> not certify that every phase currently compiles or is
> production-ready. In particular, the Phase 13 facade currently has
> unresolved method-name mismatches between `DefaultSecurity`,
> `AuthorizationContextProvider`, and `TenantContextProvider`. Phase 14
> integration testing and verification remain to be completed. Treat
> code snippets and configuration as an implementation blueprint until
> the corresponding tests pass.

------------------------------------------------------------------------

## 1. Purpose: why a shared security platform exists

A service-oriented application contains multiple business capabilities:
identity, products, orders, payments, loyalty, notifications, reporting,
and others. Each capability may need authentication, authorization,
tenant isolation, encryption, audit records, and consistent error
responses.

Without a shared security platform, every module tends to implement
these concerns independently. That creates duplication and inconsistent
behavior:

-   One module may validate a token differently from another.
-   One API may check a role while another checks a permission.
-   Tenant filtering may be forgotten in one repository query.
-   Sensitive fields may be logged or returned without masking.
-   Different modules may return different 401 and 403 response formats.
-   Security changes must be repeated in many places.

The shared security platform centralizes reusable security mechanisms
and policies. Business modules still own their business rules and data.

### The central responsibility boundary

  -----------------------------------------------------------------------
  Area                                Owns
  ----------------------------------- -----------------------------------
  Shared Security                     Reusable authentication
  (`infrastructureShared/security`)   integration, principal model,
                                      authorization evaluation, tenant
                                      context, cryptographic primitives,
                                      masking/encryption adapters, audit
                                      abstractions, common handlers and
                                      facade

  Identity / Integration capability   User and client identities,
                                      credential storage, password
                                      lifecycle, role/permission
                                      assignments, token issuance and
                                      refresh, API-key
                                      issuance/rotation/revocation,
                                      certificate-to-client registration

  Business capability (Orders,        Business data, business operations,
  Products, Loyalty, etc.)            resource-specific access policies,
                                      tenant-scoped queries, ownership
                                      and business constraints

  API / Edge layer                    External routing, rate limiting,
                                      TLS termination or mTLS forwarding
                                      policy, gateway-level controls,
                                      request-size limits and
                                      coarse-grained traffic controls

  Operations / Platform               Secret management, key rotation
                                      procedures, monitoring, alerting,
                                      log retention, deployment
                                      configuration and incident response
  -----------------------------------------------------------------------

**Important:** Shared Security validates and evaluates credentials. It
should not become the owner of user accounts, passwords, business roles
as persisted records, or business data.

------------------------------------------------------------------------

## 2. Where the security platform lives

The current project uses a modular-monolith layout. "Shared" means
shared by modules in this application; it does not mean every service in
a distributed system can access the same Java object or Spring bean.

Illustrative structure:

``` text
src/main/java/com/template/spring_service_template/
│
├── infrastructureShared/
│   ├── cache/
│   ├── middleware/
│   └── security/
│       ├── autoconfigure/
│       ├── config/
│       ├── authentication/
│       │   ├── principal/
│       │   ├── jwt/
│       │   ├── apiKey/
│       │   ├── mtls/
│       │   └── AuthenticationMechanism.java
│       ├── authorization/
│       │   ├── role/
│       │   ├── permission/
│       │   ├── evaluator/
│       │   ├── context/
│       │   ├── tenant/
│       │   ├── attribute/
│       │   └── policy/
│       ├── token/
│       ├── cryptography/
│       │   ├── random/
│       │   ├── hashing/
│       │   ├── encryption/
│       │   ├── keys/
│       │   └── config/
│       ├── dataProtection/
│       │   ├── classification/
│       │   ├── masking/
│       │   └── encryption/
│       ├── audit/
│       │   ├── event/
│       │   ├── service/
│       │   └── listener/
│       ├── handler/
│       │   ├── error/
│       │   ├── entrypoint/
│       │   └── accessdenied/
│       ├── facade/
│       │   ├── SecurityFacadeConfiguration.java
│       │   └── DefaultSecurity.java
│       └── Security.java
│
├── identity/
├── products/
├── orders/
├── loyalty/
└── ...
```

The names of business-module folders are illustrative. Keep the actual
project package and module boundaries consistent with the repository.

### Dependency direction

Business modules may depend on the public security contract and narrowly
scoped security abstractions. Shared Security must not depend on
business modules such as Orders or Products.

``` mermaid
flowchart TD
    API[HTTP API / Controllers]
    ID[Identity and Integration]
    ORD[Orders capability]
    PROD[Products capability]
    LOY[Loyalty capability]
    SEC[Shared Security]
    INF[Shared Infrastructure]
    OPS[Platform Operations]

    API --> SEC
    ID --> SEC
    ORD --> SEC
    PROD --> SEC
    LOY --> SEC
    SEC --> INF
    ID --> OPS
    SEC --> OPS
```

The diagram represents logical dependencies. In a distributed
deployment, each service contains or consumes a versioned security
library/starter and communicates over network protocols. It does not
call another service's in-memory Spring beans.

------------------------------------------------------------------------

## 3. The 14 phases at a glance

  ------------------------------------------------------------------------
                         Phase Capability            Main problem solved
  ---------------------------- --------------------- ---------------------
                             1 Security foundation   Consistent activation
                               and                   and configuration of
                               auto-configuration    security

                             2 Principal             A common
                               architecture          representation of the
                                                     authenticated actor

                             3 JWT authentication    Validate signed
                               and token validation  bearer tokens and
                                                     construct principals

                             4 API-key               Authenticate machine
                               authentication        clients using
                                                     revocable credentials

                             5 mTLS authentication   Authenticate clients
                                                     through TLS client
                                                     certificates

                             6 Authentication        Normalize different
                               mechanism integration authentication
                               / consolidation       mechanisms into the
                                                     common security
                                                     context

                             7 RBAC                  Evaluate roles and
                                                     permissions
                                                     consistently

                             8 ABAC, tenant          Enforce contextual,
                               isolation and         tenant and ownership
                               resource              rules
                               authorization         

                             9 Cryptography and key  Provide reusable
                               management            hashing, HMAC and
                                                     authenticated
                                                     encryption primitives

                            10 Data protection       Classify, mask and
                                                     encrypt sensitive
                                                     application data

                            11 Security audit        Publish structured
                                                     records of
                                                     security-relevant
                                                     actions

                            12 Standard security     Return consistent
                               handlers              authentication and
                                                     authorization errors

                            13 Public Security       Give business modules
                               facade                a stable, convenient
                                                     security API

                            14 Integration, testing  Verify the components
                               and operational       work together safely
                               readiness             
  ------------------------------------------------------------------------

**Numbering clarification:** The roadmap was expanded during
implementation. The first five capabilities include the authentication
mechanisms and their consolidation; RBAC is Phase 7. If the source tree
does not contain a separate class explicitly named for Phase 6, treat
Phase 6 as the integration/consolidation work across the principal, JWT,
API-key and mTLS components---not as an assumed completed standalone
module.

------------------------------------------------------------------------

# Part I --- The 14 phases in detail

## Phase 1 --- Security foundation and auto-configuration

### Purpose

Create the configuration foundation that controls whether the platform
security features are active and how the HTTP security chain behaves.

### Main components

-   `SecurityProperties`
-   `SecurityAutoConfiguration`
-   `SecurityConditionalConfiguration`
-   `SecurityConfiguration`
-   `SecurityFilterChainConfiguration`
-   `SecurityHeadersConfiguration`
-   `CorsConfiguration`

### What happens

1.  Spring Boot loads `SecurityAutoConfiguration`.
2.  `SecurityProperties` binds settings under `platform.security`.
3.  Conditional configuration activates the security configuration only
    when the platform security feature is enabled.
4.  The filter-chain configuration defines which requests are public and
    which require authentication.
5.  Header and CORS configuration apply cross-cutting HTTP controls.

### Example configuration

``` properties
platform.security.enabled=true
platform.security.csrf-enabled=false

platform.security.public-paths[0]=/actuator/health
platform.security.public-paths[1]=/actuator/health/**

platform.security.cors.enabled=false
platform.security.cors.allowed-origins[0]=http://localhost:3000
platform.security.cors.allowed-origins[1]=http://localhost:5173
platform.security.cors.allow-credentials=false
platform.security.cors.max-age=3600

platform.security.headers.hsts-enabled=true
platform.security.headers.hsts-max-age=31536000
platform.security.headers.hsts-include-sub-domains=false
```

### Why it matters

A shared configuration model prevents each module from inventing its own
security defaults. Public endpoints are explicit; protected endpoints
are protected by default.

### Production considerations

-   Configure CORS with exact trusted origins. Do not combine wildcard
    origins with credentials.
-   Disable CSRF only when the application uses an appropriate stateless
    authentication model and does not rely on ambient browser
    credentials such as automatically sent session cookies.
-   HSTS is meaningful when the application is served over HTTPS. Ensure
    TLS termination and forwarded-header handling are configured
    correctly.
-   Do not expose management endpoints publicly without a deliberate
    policy.
-   For a separately packaged Spring Boot starter, register
    auto-configuration through
    `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.

------------------------------------------------------------------------

## Phase 2 --- Principal architecture

### Purpose

Represent the actor associated with an authenticated request in a
consistent way, regardless of how that actor authenticated.

### Main components

-   `AuthenticationMechanism`
-   `PlatformPrincipal`
-   `UserPrincipal`
-   `ClientPrincipal`
-   `CurrentUserProvider`

### Principal model

`PlatformPrincipal` is the shared abstraction. A user and a machine
client are different kinds of actors, but both can be represented
through the same interface.

Illustrative contract:

``` java
public interface PlatformPrincipal {
    String getSubject();
    String getDisplayName();
    String getTenantId();
    AuthenticationMechanism getAuthenticationMechanism();
    Set<String> getAuthorities();

    default boolean isUser() { return false; }
    default boolean isClient() { return false; }
}
```

A `UserPrincipal` represents a human or end-user identity. A
`ClientPrincipal` represents a machine-to-machine identity.

### Authority convention

Use a predictable namespace:

-   Roles: `ROLE_ADMIN`, `ROLE_SUPPORT`, `ROLE_CUSTOMER`
-   Permissions: `orders:read`, `orders:create`, `products:update`
-   OAuth scopes: `SCOPE_orders.read`, `SCOPE_products.read` (the exact
    scope naming policy should be documented and kept consistent)

Do not confuse a role with a permission. A role is a named grouping of
access rights; a permission represents a specific action on a resource.

### What happens per request

``` mermaid
sequenceDiagram
    participant Client
    participant Filter as Authentication Filter
    participant Spring as Spring Security Context
    participant Provider as CurrentUserProvider
    Client->>Filter: HTTP request with credentials
    Filter->>Spring: Set authenticated Authentication
    Spring-->>Provider: Current Authentication
    Provider-->>Client: Optional PlatformPrincipal to application code
```

`CurrentUserProvider` reads the current Spring Security context. It does
not validate passwords or tokens and does not create identities.

### Why it matters

Business modules should not need to know whether the request was
authenticated by JWT, API key or mTLS. They need to know who the actor
is, which tenant they belong to, and what authorities they hold.

------------------------------------------------------------------------

## Phase 3 --- JWT authentication and token validation

### Purpose

Validate bearer access tokens issued by a trusted identity provider and
translate their claims into the platform principal model.

### Main components

-   `TokenClaims`
-   `TokenType`
-   `TokenValidationResult`
-   `JwtTokenValidator`
-   `PlatformJwtAuthenticationToken`
-   `JwtAuthenticationConverter`
-   `JwtSecurityConfiguration`

### Typical request

``` http
GET /api/orders
Authorization: Bearer <access-token>
```

### Validation responsibilities

The resource service should validate, as appropriate:

1.  Cryptographic signature using trusted issuer keys/JWKs.
2.  Issuer (`iss`).
3.  Expiration (`exp`) and not-before (`nbf`).
4.  Issued-at (`iat`) policy where required.
5.  Audience (`aud`) for the receiving API.
6.  Token type/use: reject refresh or ID tokens when an access token is
    required.
7.  Subject (`sub`) and required principal claims.
8.  Principal type and required client identity claims.

A token's decoded claims are not trustworthy until signature and
validation checks succeed.

### Claim mapping

Typical claim-to-platform mapping:

  -----------------------------------------------------------------------
  JWT claim                           Platform field
  ----------------------------------- -----------------------------------
  `sub`                               Principal subject

  `name`                              Display name

  `tenant_id`                         Tenant ID

  `principal_type`                    User or client

  `roles`                             Role authorities

  `permissions`                       Permission authorities

  `scope` / `scp`                     Client scopes

  `iss`, `aud`, `iat`, `exp`, `jti`   Token validation and trace metadata
  -----------------------------------------------------------------------

The exact claim names must match the identity provider's token contract.

### Configuration

``` properties
platform.security.jwt.enabled=false
platform.security.jwt.issuer-uri=${JWT_ISSUER_URI:}
platform.security.jwt.jwk-set-uri=${JWT_JWK_SET_URI:}
platform.security.jwt.audience=${JWT_AUDIENCE:}
platform.security.jwt.clock-skew-seconds=60
```

Keep JWT authentication disabled until a real issuer and JWK endpoint
are configured and integration-tested.

### Responsibility boundary

The Identity capability issues, signs, refreshes and revokes tokens.
Shared Security validates incoming access tokens. A resource API should
not issue its own tokens merely because it can validate them.

### Distributed services

Each resource service should validate tokens intended for it, normally
using the same trusted issuer and service-specific audience policy. Do
not assume that a token accepted by one API must automatically be
accepted by every other API.

------------------------------------------------------------------------

## Phase 4 --- API-key authentication

### Purpose

Authenticate machine clients that need a stable credential for
server-to-server integration, scheduled jobs or external integrations.

### Main components

-   `ApiKeyCredential`
-   `ApiKeyCredentialStore`
-   `ApiKeyValidator`
-   `ApiKeyAuthentication`
-   `ApiKeyAuthenticationProvider`
-   `ApiKeyAuthenticationFilter`
-   `ApiKeySecurityConfiguration`

### Credential design

The implemented design uses a public lookup identifier and a separate
secret:

``` text
sk_live_<key-id>.<secret>
```

The key ID allows the server to find a credential record. The secret
proves possession.

Store a keyed HMAC digest of the secret, not the raw secret. The HMAC
pepper is a server-side secret and must be stored outside source
control.

### Validation flow

``` mermaid
flowchart TD
    A[Request contains X-API-Key] --> B[Parse key ID and secret]
    B --> C[Find credential by key ID]
    C --> D{Enabled, not expired, not revoked?}
    D -- No --> X[Reject authentication]
    D -- Yes --> E[Load pepper version]
    E --> F[Calculate HMAC of presented secret]
    F --> G{Constant-time digest match?}
    G -- No --> X
    G -- Yes --> H[Create ClientPrincipal]
    H --> I[Set Spring Security context]
    I --> J[Continue request]
```

### Configuration

``` properties
platform.security.api-key.enabled=false
platform.security.api-key.header-name=X-API-Key
platform.security.api-key.active-pepper-version=v1
platform.security.api-key.peppers.v1=${API_KEY_PEPPER_V1:}
```

Enable only after the Identity/Integration capability supplies an
`ApiKeyCredentialStore` adapter and the pepper is securely configured.

### Responsibility boundary

Identity/Integration owns:

-   API-key creation and one-time secret display.
-   Key metadata and ownership.
-   Expiry, revocation and rotation.
-   Storage of the HMAC digest and pepper version reference.

Shared Security owns:

-   Credential parsing.
-   Lookup through the store port.
-   Digest verification.
-   Authentication result and principal creation.

### Security rules

-   Never log the API key or its secret.
-   Return generic authentication errors; do not reveal whether a key ID
    exists.
-   Apply scopes/permissions and rate limits to machine clients.
-   Support revocation and rotation.
-   Reject ambiguous requests that send conflicting authentication
    mechanisms unless an explicit precedence policy exists.

------------------------------------------------------------------------

## Phase 5 --- Mutual TLS (mTLS) authentication

### Purpose

Authenticate a connecting client using a TLS client certificate. This is
especially useful for controlled service-to-service communication and
partner integrations.

### Main components

-   `MtlsCertificateFingerprint`
-   `MtlsAuthenticationManager`
-   `MtlsAuthenticationProvider`
-   `MtlsClientIdentityStore`
-   `MtlsSecurityConfiguration`
-   Spring Security X.509 integration

### Flow

1.  The TLS endpoint requests a client certificate.
2.  TLS infrastructure validates the certificate chain against trusted
    certificate authorities and applies expiry/revocation policy.
3.  Spring Security extracts a stable certificate identity, such as a
    SHA-256 fingerprint.
4.  `MtlsClientIdentityStore` maps the certificate identity to a
    registered client.
5.  The authentication manager returns a client
    authentication/principal.
6.  Authorization policies evaluate that client's permissions and tenant
    context.

### Critical distinction

A SHA-256 certificate fingerprint identifies certificate bytes. It does
**not** by itself validate:

-   The certificate chain.
-   The issuing CA.
-   Certificate validity dates.
-   Revocation status.
-   Whether the certificate is authorized for this application.

Those checks belong to TLS configuration and the certificate
trust/revocation infrastructure.

### Configuration

``` properties
platform.security.mtls.enabled=false
```

Enable only after the certificate trust store, client certificate
requirement, identity mapping and deployment topology have been tested.

### Reverse-proxy warning

If TLS terminates at a load balancer or gateway, the application must
not blindly trust a client-certificate header supplied by arbitrary
callers. The proxy-to-application channel must be trusted and the proxy
must strip caller-supplied copies of forwarded certificate headers.

------------------------------------------------------------------------

## Phase 6 --- Authentication mechanism integration and consolidation

### Purpose

Ensure JWT, API key and mTLS authentication produce a consistent Spring
Security context and the same platform principal contract.

This phase is an integration concern across Phases 2--5. It is not
permission to accept every credential type on every endpoint.

### Shared result

All successful mechanisms should produce an authenticated Spring
`Authentication` whose principal implements `PlatformPrincipal`.

  Mechanism   Typical actor                Principal
  ----------- ---------------------------- --------------------------------------
  JWT         User or client               `UserPrincipal` or `ClientPrincipal`
  API key     Machine client               `ClientPrincipal`
  mTLS        Registered service/partner   `ClientPrincipal`

### Endpoint policy

Define which mechanisms are allowed for each endpoint. For example:

-   Customer-facing order endpoint: JWT user access token.
-   Partner integration endpoint: API key or mTLS, if explicitly
    designed for that partner.
-   Internal service endpoint: service JWT or mTLS.
-   Health endpoint: public or separately restricted, depending on
    deployment.

Do not silently fall back from one invalid credential to another. Do not
let the presence of multiple credentials create ambiguous identity.

### Why it matters

The application layer can work with one principal model while the
authentication adapters remain replaceable. This reduces coupling
between business logic and transport-level credential formats.

------------------------------------------------------------------------

## Phase 7 --- Role-Based Access Control (RBAC)

### Purpose

Make authorization decisions using roles and permissions in a consistent
way.

### Main components

-   `RoleAuthority`
-   `PermissionAuthority`
-   `Role`
-   `Permission`
-   `PlatformAuthorizationService`
-   `DefaultPlatformAuthorizationService`
-   `AuthorizationConfiguration`

### Example policy

An order endpoint might require:

``` java
@PreAuthorize("hasAuthority('orders:read')")
public OrderView getOrder(String orderId) {
    // ...
}
```

An administrative operation might require:

``` java
@PreAuthorize("hasRole('ADMIN')")
public void disableCustomer(String customerId) {
    // ...
}
```

Spring's `hasRole('ADMIN')` convention checks the `ROLE_ADMIN`
authority. If using `hasAuthority`, provide the full authority string.

### Programmatic checks

A business application service can use the shared
`PlatformAuthorizationService` or the public `Security` facade to check
a role or permission. Prefer declarative method security for simple
boundary checks and programmatic evaluation when the decision depends on
runtime business context.

### Responsibility boundary

Identity owns the role/permission assignments and their lifecycle.
Shared Security interprets the authorities carried by a validated
identity and evaluates them. Business modules decide which permission is
required for each business operation.

### Least privilege

Do not give every authenticated user a broad role. Define narrow
permissions and grant only what the actor needs.

------------------------------------------------------------------------

## Phase 8 --- ABAC, tenant isolation and resource-level authorization

### Purpose

RBAC alone cannot express every decision. A user may have `orders:read`
but should only read orders in their tenant, or perhaps only orders they
own.

Attribute-Based Access Control (ABAC) evaluates context and resource
attributes in addition to roles and permissions.

### Main components

-   `AuthorizationContext`
-   `AuthorizationContextProvider`
-   `TenantContext`
-   `TenantContextProvider`
-   `TenantAccessEvaluator`
-   `ResourceAttributes`
-   `ResourceOwnership`
-   `PolicyDecision`
-   `AuthorizationPolicy`
-   `DefaultAuthorizationPolicy`

### Authorization context

The context may contain:

-   Subject.
-   Tenant ID.
-   Authentication mechanism.
-   Authorities.
-   Whether the actor is a user or client.
-   Additional trusted attributes.

Only trusted, validated attributes should influence authorization. Do
not accept a tenant ID or role supplied in an ordinary request body as
proof of identity.

### Example: order access

A request to read an order should satisfy all applicable conditions:

1.  The actor is authenticated.
2.  The actor has `orders:read`.
3.  The order belongs to the actor's tenant.
4.  If the policy is owner-only, the actor owns the order or has a
    separately authorized administrative permission.

### Enforce tenant scope in the database

A critical rule: do not fetch an arbitrary record by ID and rely only on
a later Java check. Include tenant scope in the repository query.

Prefer:

``` java
Optional<Order> findByIdAndTenantId(String orderId, String tenantId);
```

over:

``` java
Optional<Order> findById(String orderId);
```

Then apply resource ownership and additional policy checks as required.

### Example service flow

``` java
public OrderView getOrder(String orderId) {
    TenantContext tenant = security.tenantContext()
        .orElseThrow(() -> new AccessDeniedException("Tenant context required"));

    Order order = orderRepository
        .findByIdAndTenantId(orderId, tenant.tenantId())
        .orElseThrow(() -> new OrderNotFoundException(orderId));

    // Apply the resource-specific ownership/business policy here.
    return mapper.toView(order);
}
```

This is illustrative; adapt the repository, exception and facade method
names to the actual project.

### Fail closed

If a tenant is required but missing, deny the operation. Do not default
to another tenant or treat a missing tenant as global access.

### Cross-service propagation

A service should not trust an arbitrary `X-Tenant-ID` header. Tenant
identity should be derived from a validated token or a trusted
service-to-service identity/context contract. If a gateway injects
headers, secure the gateway-to-service channel and strip caller-supplied
copies.

------------------------------------------------------------------------

## Phase 9 --- Cryptography and key management

### Purpose

Provide common cryptographic primitives so business modules do not write
their own ad hoc cryptographic code.

### Main components

-   `SecureRandomGenerator`
-   `DigestService`
-   `Sha256DigestService`
-   `HmacService`
-   `HmacSha256Service`
-   `EncryptionKeyProvider`
-   `ConfiguredEncryptionKeyProvider`
-   `CryptographyProperties`
-   `EncryptionService`
-   `AesGcmEncryptionService`
-   `CryptographyConfiguration`

### Capabilities

  -----------------------------------------------------------------------
  Capability                          Use
  ----------------------------------- -----------------------------------
  Secure random bytes                 Nonces, random identifiers and
                                      secret generation

  SHA-256 digest                      Integrity identifiers, fingerprints
                                      and non-password digests

  HMAC-SHA-256                        Keyed verification, such as API-key
                                      secret verification

  AES-256-GCM                         Confidentiality plus
                                      integrity/authentication for
                                      sensitive fields
  -----------------------------------------------------------------------

### AES-GCM envelope

The supplied design uses a versioned envelope similar to:

``` text
a1.<key-id>.<base64url-nonce>.<base64url-ciphertext-and-tag>
```

The version and key ID allow the decryptor to choose the correct key and
format. AES-GCM uses a 12-byte nonce and a 128-bit authentication tag in
the proposed implementation.

### Configuration

``` properties
platform.security.cryptography.enabled=false
platform.security.cryptography.active-key-id=v1
platform.security.cryptography.keys.v1=${ENCRYPTION_KEY_V1:}
```

The key should be a securely generated 32-byte value encoded as Base64.
Never commit actual keys to Git.

### Critical security rules

-   Do not use plain SHA-256 for password storage. Use a password
    hashing algorithm such as Argon2id or BCrypt through Spring
    Security's `PasswordEncoder`.
-   Do not reuse an AES encryption key as an HMAC pepper.
-   AES-GCM nonce uniqueness under a given key is essential. Establish
    usage limits, monitoring and key rotation appropriate to the data
    volume.
-   Retain old decryption keys while ciphertext encrypted with them
    remains in use.
-   Production keys should be delivered through a secret manager or KMS,
    not ordinary application properties committed to source control.
-   JWT signing keys are owned by the token issuer; this module's
    primitives do not make the shared library a token issuer.

------------------------------------------------------------------------

## Phase 10 --- Data protection

### Purpose

Apply consistent data classification, display masking and encryption
wrappers to sensitive application fields.

### Main components

-   `DataClassification`
-   `MaskingStrategy`
-   `DataMaskingService`
-   `DefaultDataMaskingService`
-   `SensitiveDataProtectionService`
-   `DefaultSensitiveDataProtectionService`
-   `DataProtectionConfiguration`

### Classification model

  -----------------------------------------------------------------------
  Classification          Meaning                 Example handling
  ----------------------- ----------------------- -----------------------
  `PUBLIC`                Approved for public     No masking normally
                          display                 

  `INTERNAL`              Internal operational    Partial masking where
                          information             appropriate

  `CONFIDENTIAL`          Sensitive business or   Restricted display and
                          personal data           controlled access

  `RESTRICTED`            Highest sensitivity     Strong access control
                                                  and full masking in
                                                  ordinary views
  -----------------------------------------------------------------------

The classification-to-masking mapping is a display policy. It is not an
authorization decision.

### Masking examples

Illustrative outputs:

  Original value        Strategy   Example masked value
  --------------------- ---------- ----------------------
  `faraz@example.com`   EMAIL      `f***@example.com`
  `0501234567`          PHONE      `******4567`
  `1234567812345678`    CARD       `************5678`

Exact masking output depends on the implementation. Avoid assuming that
a mask is suitable for every data format.

### Encryption versus masking

-   **Masking** changes what a user sees. The stored original value
    remains unchanged.
-   **Encryption** protects stored or transmitted data and requires
    controlled decryption.
-   **Authorization** decides whether the actor may access the data at
    all.

These are separate controls. Masking is not a replacement for access
control, and encryption is not a replacement for authorization.

### Example usage

``` java
String displayEmail = security.mask(
    customer.getEmail(),
    MaskingStrategy.EMAIL
);
```

For fields that must be encrypted at rest, use
`SensitiveDataProtectionService` through an application-owned
persistence adapter or the approved facade. Do not encrypt passwords;
password verifiers must be one-way password hashes.

------------------------------------------------------------------------

## Phase 11 --- Security audit

### Purpose

Create structured records for security-relevant actions so that security
operations, incident response and compliance investigations have useful
evidence.

### Main components

-   `SecurityAuditEvent`
-   `SecurityAuditAction`
-   `SecurityAuditOutcome`
-   `SecurityAuditService`
-   `DefaultSecurityAuditService`
-   `SecurityAuditEventListener`

### Example audit actions

-   Authentication success or failure.
-   Token validation failure.
-   API-key authentication.
-   mTLS authentication.
-   Authorization denial.
-   Sensitive-data access.
-   Credential change.
-   API-key creation or revocation.
-   Security configuration change.

### Event fields

The proposed event contains:

-   Event ID and timestamp.
-   Action and outcome.
-   Subject and tenant.
-   Authentication mechanism.
-   Resource type and resource ID.
-   Reason code.
-   Request ID and correlation ID.

### Example usage

``` java
security.audit(
    SecurityAuditAction.AUTHORIZATION,
    SecurityAuditOutcome.DENIED,
    "Order",
    orderId,
    "TENANT_MISMATCH"
);
```

Use stable reason codes rather than sensitive exception text.

### Current design limitation

The initial implementation publishes an application event and logs it.
That is a useful starting point, but a log listener is not automatically
a durable audit system.

For production, decide:

-   Whether audit delivery is synchronous or asynchronous.
-   Whether an audit failure should block the business operation.
-   How events are persisted and protected from tampering.
-   Retention and access controls.
-   How duplicate events are handled.
-   Whether an outbox is needed to reliably publish events alongside
    database transactions.

Never place passwords, access tokens, API-key secrets, private keys or
unnecessary personal data in audit records.

------------------------------------------------------------------------

## Phase 12 --- Standard security handlers

### Purpose

Return a consistent response when a request is unauthenticated or
authenticated but not authorized.

### Main components

-   `SecurityErrorCode`
-   `SecurityErrorResponse`
-   `SecurityErrorResponseWriter`
-   `PlatformAuthenticationEntryPoint`
-   `PlatformAccessDeniedHandler`
-   `SecurityHandlerConfiguration`

### HTTP semantics

  -------------------------------------------------------------------------------
                        Status Meaning               Handler
  ---------------------------- --------------------- ----------------------------
                           401 Missing or invalid    `AuthenticationEntryPoint`
                               authentication        

                           403 Authentication        `AccessDeniedHandler`
                               succeeded, but access 
                               is denied             
  -------------------------------------------------------------------------------

### Example response

``` json
{
  "timestamp": "2026-12-04T12:00:00Z",
  "status": 403,
  "error": "Forbidden",
  "code": "INSUFFICIENT_PERMISSION",
  "message": "You do not have permission to perform this operation.",
  "path": "/api/orders/123",
  "requestId": "request-id",
  "correlationId": "correlation-id"
}
```

The timestamp and identifiers above are examples, not actual runtime
values.

### Why it matters

Clients can handle security failures consistently across modules.
Request and correlation IDs help operators connect an HTTP error to logs
and audit events.

### Integration requirement

The shared handlers must be wired into:

-   The main `HttpSecurity.exceptionHandling` configuration.
-   OAuth2 resource-server exception handling.
-   Custom API-key authentication filters.
-   Any other custom authentication adapter.

A handler bean existing in the Spring context does not prove every
filter uses it. Verify each entry point and access-denied path.

Do not catch every downstream exception and turn it into 401. A database
failure or programming error is not an authentication failure.

------------------------------------------------------------------------

## Phase 13 --- Public Security facade

### Purpose

Expose a stable, easy-to-use API to business modules without making each
module depend on every low-level security component.

### Main components

-   `Security`
-   `DefaultSecurity`
-   `SecurityFacadeConfiguration`

### Concept

`Security` is the public contract. `DefaultSecurity` delegates to the
principal provider, authorization service, context providers, masking
service, optional sensitive-data protection service and audit service.

Illustrative use in a business application service:

``` java
@Service
public class OrderApplicationService {

    private final Security security;
    private final OrderRepository orderRepository;

    public OrderApplicationService(
            Security security,
            OrderRepository orderRepository
    ) {
        this.security = security;
        this.orderRepository = orderRepository;
    }

    public OrderView getOrder(String orderId) {
        if (!security.isAuthenticated()) {
            throw new AccessDeniedException("Authentication required");
        }

        if (!security.hasPermission("orders:read")) {
            throw new AccessDeniedException("Permission required");
        }

        TenantContext tenant = security.tenantContext()
            .orElseThrow(() -> new AccessDeniedException("Tenant required"));

        Order order = orderRepository
            .findByIdAndTenantId(orderId, tenant.tenantId())
            .orElseThrow(() -> new OrderNotFoundException(orderId));

        return toView(order);
    }
}
```

The example demonstrates the boundary, not a complete order
implementation. Prefer method-security annotations for simple checks and
keep tenant scoping in repository queries.

### What belongs in the facade

The facade may expose:

-   Current principal, user or client.
-   Required principal accessors.
-   Authentication state.
-   Role and permission checks.
-   Authorization and tenant context.
-   Data masking.
-   Optional sensitive-data encryption/decryption.
-   Security audit publishing.

It should not expose every internal implementation class or allow
callers to set the authenticated principal.

### Important current implementation issue

The current work encountered unresolved calls for:

-   `AuthorizationContextProvider.getCurrentContext()` versus proposed
    alternatives.
-   `TenantContextProvider.getCurrentTenant()` versus proposed
    alternatives.

The replacement method names must be taken from the actual provider
class declarations. Do not keep changing names by guesswork. Align
`DefaultSecurity` to the real provider APIs, compile, then test the
facade bean.

Also verify that `SecurityFacadeConfiguration` does not create duplicate
`AuthorizationContextProvider` or `TenantContextProvider` beans if
`AuthorizationConfiguration` already registers them.

### Why the facade matters

Business modules depend on one stable contract. Internal implementations
can evolve without forcing every application service to understand JWT
converters, API-key filters, cryptographic providers or audit listeners.

------------------------------------------------------------------------

## Phase 14 --- Integration, testing and operational readiness

### Purpose

Prove that the components work together, fail safely and can be operated
in the target deployment.

A successful compilation is necessary but insufficient. Security
requires tests of both allowed and denied paths.

### A. Compile and start

Run from the project root:

``` powershell
.\mvnw.cmd clean compile
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Resolve compile errors before moving to runtime tests. Then verify
application startup, bean creation, database connectivity, Redis
connectivity and security filter-chain creation.

### B. Unit-test matrix

  -----------------------------------------------------------------------
  Component               Positive test           Negative test
  ----------------------- ----------------------- -----------------------
  JWT validator           Correct issuer,         Wrong issuer/audience,
                          audience, signature and expired token, refresh
                          access token accepted   token or missing
                                                  subject rejected

  JWT converter           Claims map to expected  Unsupported principal
                          principal and           type rejected
                          authorities             

  API-key validator       Correct secret creates  Wrong secret, expired,
                          client principal        revoked or disabled key
                                                  rejected

  mTLS manager            Trusted registered      Unknown or invalid
                          certificate maps to     certificate identity
                          client                  rejected

  RBAC                    Required                Missing authority
                          role/permission grants  denies access
                          access                  

  ABAC                    Matching tenant and     Missing/mismatched
                          ownership allow access  tenant or owner denied

  Cryptography            Encrypt then decrypt    Tampered ciphertext or
                          returns original        unknown key rejected
                          plaintext               

  Masking                 Expected masking        Null/empty/malformed
                          strategy applied        values handled
                                                  according to contract

  Audit                   Event contains correct  Sensitive credential
                          actor, action and       values are never
                          correlation fields      recorded

  Handlers                401/403 response schema No token, secret or
                          is consistent           stack trace leaks

  Facade                  Delegates to correct    Missing optional
                          underlying services     encryption service
                                                  fails clearly
  -----------------------------------------------------------------------

### C. Integration-test matrix

At minimum, test these HTTP scenarios:

  -----------------------------------------------------------------------
  Scenario                            Expected result
  ----------------------------------- -----------------------------------
  Public health endpoint              Allowed according to configuration

  Protected endpoint without          401
  credentials                         

  Protected endpoint with valid       Request reaches controller
  access token                        

  Invalid/expired token               401

  Authenticated principal without     403
  required permission                 

  API key with valid registered       Authenticated client
  credential                          

  Revoked API key                     401

  Trusted mTLS client                 Authenticated client

  Unknown certificate identity        Rejected

  Tenant A requests Tenant B resource Denied or not found according to
                                      information-disclosure policy

  Sensitive field returned in a       Correctly masked
  restricted view                     

  Security denial                     Structured audit event emitted
                                      where policy requires
  -----------------------------------------------------------------------

Use test keys and test certificates only. Do not put production
credentials in test resources.

### D. Test tenant isolation at the persistence boundary

Create at least two tenants and records belonging to each. Authenticate
as a principal from Tenant A and attempt to access Tenant B's records by
guessing their IDs.

Verify that the database query itself is tenant-scoped and that no
alternate path (update, delete, export, search, batch job) bypasses the
tenant condition.

### E. Configuration profiles

Use separate configuration profiles:

-   Local development: security adapters disabled unless test
    credentials and local infrastructure are configured.
-   Automated tests: deterministic test keys/certificates and mock
    identity stores.
-   Staging: issuer, JWK, API-key store, certificate trust and secret
    manager configured.
-   Production: managed secrets/KMS, TLS, monitored audit delivery,
    explicit CORS, restricted actuator endpoints and documented rotation
    procedures.

Never use development secrets in staging or production.

### F. Operational readiness checklist

-   [ ] JWT issuer and audience are documented per API.
-   [ ] API-key creation, rotation and revocation workflows are owned by
    Identity/Integration.
-   [ ] mTLS trust anchors and certificate revocation process are
    documented.
-   [ ] Encryption key rotation and old-key retirement are documented.
-   [ ] HMAC pepper rotation strategy is documented.
-   [ ] Tenant scoping is enforced in repositories and background jobs.
-   [ ] Audit persistence, retention and tamper protection are defined.
-   [ ] 401 and 403 handlers are wired into every authentication path.
-   [ ] Secrets are not stored in Git or application logs.
-   [ ] Security metrics and alerts are configured.
-   [ ] Dependency versions and vulnerability updates are managed.
-   [ ] Authorization policies are reviewed for least privilege.
-   [ ] Negative tests run in CI.

------------------------------------------------------------------------

# Part II --- How every business module uses shared security

## 4. Example: a request through the whole platform

Consider a user requesting:

``` http
GET /api/orders/ORD-1001
Authorization: Bearer <access-token>
```

The request passes through these logical stages:

``` mermaid
flowchart TD
    A[HTTP request] --> B[Middleware: request and correlation IDs]
    B --> C[Security filter chain]
    C --> D[JWT signature and claim validation]
    D --> E[PlatformPrincipal created]
    E --> F[Spring SecurityContext]
    F --> G[Controller]
    G --> H[Order application service]
    H --> I[RBAC: orders:read]
    I --> J[ABAC: tenant and ownership policy]
    J --> K[Repository query scoped by tenant]
    K --> L[Data protection: mask response fields]
    L --> M[Audit relevant sensitive action]
    M --> N[HTTP response]
```

Not every request needs every step. For example, a read operation may
not need field encryption, and not every read needs a separate audit
event. Apply the controls required by the data classification and
policy.

## 5. Example: using the same platform in different capabilities

### Identity / Integration

Uses shared security for:

-   Common principal and authorization abstractions.
-   Password verification through an appropriate password encoder.
-   Audit events for credential changes and API-key lifecycle.
-   Cryptographic primitives for API-key digest verification and secure
    secret generation.
-   Common error response contracts.

Identity remains responsible for account records, credential lifecycle,
token issuance and refresh.

### Products

Uses shared security for:

-   Requiring `products:read` or `products:update`.
-   Enforcing tenant scope for product records where products are
    tenant-owned.
-   Masking confidential supplier or customer-linked data.
-   Auditing sensitive changes.

Products owns product catalog entities, pricing rules, inventory rules
and repositories.

### Orders

Uses shared security for:

-   Requiring `orders:create`, `orders:read`, `orders:update` or other
    permissions.
-   Restricting orders to the authenticated tenant.
-   Enforcing ownership or delegated access.
-   Masking personal details in order views.
-   Auditing sensitive order access and administrative changes.

Orders owns order state transitions, order persistence and business
invariants.

### Loyalty

Uses shared security for:

-   Requiring permissions for balance, points and redemption operations.
-   Tenant and account ownership checks.
-   Protecting sensitive customer attributes.
-   Auditing points adjustments and administrative operations.

Loyalty owns points calculation, expiry, redemption and reward rules.

### Notifications

Uses shared security for:

-   Authenticating internal clients.
-   Restricting which services may request which notification actions.
-   Masking recipient details in logs.
-   Auditing administrative or sensitive notification events.

Notifications owns message templates, delivery providers, retries and
delivery status.

------------------------------------------------------------------------

## 6. Service-to-service security in a distributed SOA

A modular monolith and a distributed SOA have different runtime
boundaries.

### Modular monolith

Within one Spring Boot process:

-   Modules can inject the `Security` bean.
-   They share one Spring Security context for the current request.
-   Shared infrastructure components are in-process dependencies.
-   Internal module calls should still respect application-service
    boundaries and authorization policy.

### Distributed services

Across independently deployed services:

-   A Spring bean cannot be injected into another process.
-   Each service must include the shared security library/starter or
    implement the same documented contract.
-   Each service validates the incoming credential or uses a trusted
    service identity mechanism.
-   Network calls need explicit authentication, authorization, timeouts
    and tracing.
-   Tenant context must be propagated through a trusted, verifiable
    mechanism.
-   Do not serialize or forward an in-memory `SecurityContext`.

### Recommended service-to-service options

**Option A --- OAuth2 client credentials / service JWT**

A calling service obtains a short-lived access token for its own client
identity. The receiving service validates the issuer, signature,
audience, expiry and scopes/permissions.

**Option B --- mTLS**

The caller presents a client certificate. The receiver validates the
certificate at the TLS boundary and maps it to a registered service
identity.

**Option C --- API key**

Use only where appropriate for partner or legacy integrations. Prefer
short-lived, scoped credentials where feasible, with secure storage,
rotation and revocation.

Do not treat all three as interchangeable. Choose a mechanism based on
trust boundaries, operational capability and threat model.

### Example: Orders calls Loyalty

``` mermaid
sequenceDiagram
    participant Client
    participant Orders
    participant Identity as Identity Provider
    participant Loyalty

    Client->>Orders: Request with user access token
    Orders->>Orders: Validate token and authorize order action
    Orders->>Identity: Obtain/refresh service credential if required
    Identity-->>Orders: Service access token
    Orders->>Loyalty: Request with service token and permitted context
    Loyalty->>Loyalty: Validate token, audience and service permissions
    Loyalty->>Loyalty: Enforce its own tenant and resource policies
    Loyalty-->>Orders: Result
    Orders-->>Client: Response
```

This is an architectural example. In production, token acquisition and
propagation must follow the identity provider's supported OAuth2 flow.
Do not forward a user's bearer token to another service unless an
explicit delegated-token design (such as token exchange/on-behalf-of)
has been designed and validated.

### Trust rule

A downstream service must make its own authorization decision. A request
being authorized by Orders does not automatically authorize the same
operation in Loyalty.

------------------------------------------------------------------------

## 7. How to package shared security for reuse

When the modular monolith is stable, extract the shared security code
into a versioned library or Spring Boot starter.

A possible future layout:

``` text
platform-security/
├── platform-security-core/
├── platform-security-web/
├── platform-security-jwt/
├── platform-security-apikey/
├── platform-security-mtls/
├── platform-security-crypto/
├── platform-security-audit/
└── platform-security-spring-boot-starter/
```

This is a future extraction option, not a requirement to split the
current project immediately.

### Suggested module responsibilities

-   `core`: principal contracts, authorization contracts and common
    types.
-   `web`: servlet filter chain, handlers, request integration.
-   `jwt`: resource-server validation and claim conversion.
-   `apikey`: API-key authentication adapter and store port.
-   `mtls`: X.509 authentication adapter and identity-store port.
-   `crypto`: hashing, HMAC, encryption and key-provider abstractions.
-   `audit`: audit event contract and publisher interfaces.
-   `starter`: auto-configuration and property binding.

Keep dependencies optional where practical. A service that only needs
JWT validation should not be forced to configure API-key peppers or
encryption keys.

### Versioning

-   Publish immutable versions.
-   Document breaking changes to public contracts.
-   Keep service configuration compatible with the library version.
-   Add migration notes for changed claims, authorities, properties and
    event schemas.
-   Avoid sharing persistence entities between services. Share contracts
    and adapters, not another service's database model.

------------------------------------------------------------------------

# Part III --- Design rules and common mistakes

## 8. Non-negotiable design rules

1.  **Authentication is not authorization.** A valid identity does not
    automatically grant access.
2.  **Roles are not permissions.** Use clear, stable authority naming.
3.  **Tenant isolation is a data-access rule.** Enforce it in repository
    queries and background processing, not only in controllers.
4.  **Business modules own business policies.** Shared Security provides
    reusable mechanisms and evaluation primitives.
5.  **Identity owns credentials.** Shared Security should not become the
    user database or token-issuance service.
6.  **Never trust client-supplied identity attributes.** Derive identity
    and tenant context from validated credentials or trusted internal
    contracts.
7.  **Do not log secrets.** This includes passwords, bearer tokens,
    API-key secrets, private keys and encryption key material.
8.  **Do not use plain hashes for passwords.** Use a dedicated password
    hashing algorithm.
9.  **Encryption requires key lifecycle management.** Key generation,
    storage, rotation, recovery and retirement are part of the feature.
10. **Audit logs need operational design.** A log statement alone is not
    a durable audit trail.
11. **401 and 403 are different.** Missing/invalid authentication is
    401; authenticated but unauthorized is 403.
12. **Every service makes its own access decision.** Upstream
    authorization does not automatically authorize downstream
    operations.
13. **Fail closed.** Missing tenant context, invalid credentials or
    unavailable required policy data should not silently grant access.
14. **Configuration must be explicit.** Do not enable an adapter until
    its external dependencies and secrets are configured.

## 9. Common implementation mistakes

  -----------------------------------------------------------------------
  Mistake                 Why it is dangerous     Correct approach
  ----------------------- ----------------------- -----------------------
  Adding a facade without Compile errors and      Use exact declared
  checking provider APIs  inconsistent contracts  provider methods and
                                                  compile

  Registering the same    Ambiguous or duplicate  Define one owner for
  provider in two         beans                   each bean
  configurations                                  

  Enabling JWT without a  Authentication cannot   Keep disabled until
  trusted issuer/JWK      be safely validated     configured and tested
  source                                          

  Enabling API keys       No authoritative key    Implement the
  without a               lookup                  Identity-owned store
  credential-store                                adapter
  adapter                                         

  Treating a fingerprint  Untrusted certificates  Validate chain, dates,
  as full certificate     may be accepted         trust and revocation at
  validation                                      TLS layer

  Checking tenant only    Cross-tenant data may   Scope the repository
  after fetching a record be exposed              query by tenant

  Treating masking as     Unauthorized callers    Authorize first, then
  access control          may still receive data  shape/mask the response

  Logging audit events    Events may be lost or   Define durable,
  only to console         altered                 access-controlled audit
                                                  storage

  Returning 401 for every Hides real server       Map authentication and
  exception               errors and breaks HTTP  authorization failures
                          semantics               separately

  Forwarding user bearer  Expands token exposure  Use service credentials
  tokens to every service and audience risk       or a designed
                                                  delegated-token flow
  -----------------------------------------------------------------------

------------------------------------------------------------------------

# Part IV --- Recommended implementation order and completion gates

## 10. Recommended verification sequence

Because some phases depend on earlier components, verify in this order:

### Gate 1 --- Foundation

-   [ ] Phase 1 configuration binds and application context starts.
-   [ ] Public and protected routes behave as intended.
-   [ ] Security headers and CORS behavior are tested.

### Gate 2 --- Principal and authentication

-   [ ] Phase 2 principal classes compile and expose consistent getters.
-   [ ] Phase 3 JWT validation tests pass with a test issuer/key set.
-   [ ] Phase 4 API-key validator tests pass with a test credential
    store.
-   [ ] Phase 5 mTLS provider and manager signatures match and tests
    pass.
-   [ ] Phase 6 mechanisms all populate a consistent authenticated
    principal.

### Gate 3 --- Authorization

-   [ ] Phase 7 role and permission checks pass.
-   [ ] Phase 8 tenant and ownership policies deny cross-tenant access.
-   [ ] Repository queries enforce tenant scope.

### Gate 4 --- Data protection and observability

-   [ ] Phase 9 crypto round-trip and tamper tests pass.
-   [ ] Phase 10 masking and sensitive-data protection tests pass.
-   [ ] Phase 11 audit events contain safe, useful metadata.
-   [ ] Phase 12 401/403 handlers are wired to every authentication
    path.

### Gate 5 --- Public integration

-   [ ] Phase 13 `Security` interface matches `DefaultSecurity`.
-   [ ] Provider method names match actual source declarations.
-   [ ] No duplicate provider beans exist.
-   [ ] `SecurityFacadeConfiguration` creates exactly one facade bean.
-   [ ] Business modules use the facade or narrower contracts
    appropriately.

### Gate 6 --- Release readiness

-   [ ] Phase 14 unit and integration tests pass.
-   [ ] `.\mvnw.cmd clean test` succeeds.
-   [ ] Application starts with intended profile.
-   [ ] CI runs the security test suite.
-   [ ] Secrets, key rotation, audit retention and incident procedures
    are documented.

------------------------------------------------------------------------

## 11. What "complete" means

The security platform is not complete merely because all 14 folders or
classes exist.

It is complete for a given deployment when:

-   Required authentication mechanisms are configured and tested.
-   Each endpoint has an explicit authentication and authorization
    policy.
-   Tenant boundaries are enforced at persistence and service
    boundaries.
-   Sensitive data has documented classification and handling.
-   Cryptographic keys are managed outside source control.
-   Security audit events are reliably delivered and retained according
    to policy.
-   Every authentication path uses consistent error handling.
-   All consuming modules use the shared contracts without circular
    dependencies.
-   Negative tests prove unauthorized access is denied.
-   Operational owners can rotate credentials, keys and certificates and
    respond to incidents.

Different services may enable different subsets. A Products API may need
JWT and tenant authorization but not API-key authentication. A partner
integration may need mTLS. A background worker may use a service
identity. Reuse the platform; do not turn on every feature everywhere.

------------------------------------------------------------------------

## 12. Final mental model

Think of the shared security platform as a set of layers around each
business operation:

``` text
WHO is calling?
    Authentication + PlatformPrincipal

WHAT may the caller do?
    RBAC + permissions

UNDER WHAT CONDITIONS?
    ABAC + tenant + ownership + resource policy

HOW is sensitive information handled?
    Classification + masking + encryption

WHAT security-relevant event occurred?
    Audit

HOW does the API communicate a denial?
    Standard 401 / 403 handlers

HOW do modules consume these capabilities?
    Public Security facade and stable contracts
```

The business module still owns the business operation. Shared Security
supplies the common identity, policy, protection and audit capabilities
that make that operation safe and consistent across the application and,
when packaged correctly, across independently deployed services.
