# Shared Cache Usage Guide

A production-oriented reference for using the shared Redis cache infrastructure across business services.

> **Core principle:** Business services decide *what* to cache and *when* to invalidate it. Shared cache infrastructure controls *how* caching works: Redis connectivity, key generation, serialization, TTL, metrics and eviction.

The infrastructure supports three cache isolation strategies:

| Strategy | Purpose | Example |
|---|---|---|
| `GLOBAL` | Shared data across all users | Public products, categories |
| `USER` | Data isolated per authenticated user | User profile, preferences |
| `TENANT` | Data isolated per organization or tenant | Company settings, tenant reports |

---

## 1. Choose the right approach

| Requirement | Recommended approach |
|---|---|
| Cache a query result | `@PlatformCacheable` |
| Invalidate cached data | `@PlatformCacheEvict` |
| Cache data for all users | `keyStrategy = GLOBAL` |
| Cache data per authenticated user | `keyStrategy = USER` |
| Cache data per tenant | `keyStrategy = TENANT` |
| Perform conditional or manual caching | Inject the shared `Cache` facade |
| Invalidate after transaction commit | Transaction-aware eviction mechanism |

Do not create separate `RedisTemplate`, `RedisCacheManager`, serializers or Redis connections inside individual business services.

---

## 2. Configure the shared cache

In the service's `application.properties`:

```properties
# Shared cache switch
platform.cache.enabled=true

# Service-specific namespace
spring.application.name=product-service
platform.cache.service-name=${spring.application.name}

# Default expiration
platform.cache.default-ttl=10m

# Cache-specific expiration
platform.cache.ttl.products=30m
platform.cache.ttl.users=15m
platform.cache.ttl.orders=2m

# Cache behavior
platform.cache.cache-null-values=false
platform.cache.metrics-enabled=true
```

The cache name must match the TTL property suffix.

```java
@PlatformCacheable(cacheNames = "products")
```

Matches:

```properties
platform.cache.ttl.products=30m
```

If no specific TTL exists, the configured default TTL applies.

### Required key generator bean

Your shared cache configuration must register the bean referenced by the composed annotations:

```java
@Bean("keyGenerator")
public KeyGenerator keyGenerator() {
    return new CacheKeyGenerator();
}
```

For example, this can be declared inside `CacheSettings` if that class is already imported by `CacheAutoConfiguration`.

Without this bean, Spring cannot resolve the configured `keyGenerator`.

---

## 3. Global caching

Use `GLOBAL` for data that is identical for every user.

Examples:

- Public product catalog
- Categories
- Public configuration
- Country lists
- Public reference data

```java
@Service
public class ProductQueryService {

    private final ProductRepository productRepository;

    public ProductQueryService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @PlatformCacheable(
        cacheNames = "products",
        keyStrategy = CacheKeyStrategy.GLOBAL
    )
    public List<Product> findAll() {
        return productRepository.findAll();
    }
}
```

### How it works

1. Spring generates a cache key from the method arguments.
2. Redis is checked before the database query executes.
3. On a cache hit, Spring returns the cached result.
4. On a cache miss, the method executes.
5. The result is stored using the configured TTL.

The `GLOBAL` strategy is the default, so explicitly specifying it is optional.

---

## 4. User-specific caching

Use `USER` when the returned data depends on the authenticated user.

Examples:

- User profile
- User preferences
- Personal dashboard
- Shopping cart
- Private notifications
- User-specific reports

```java
@Service
public class UserQueryService {

    private final UserRepository userRepository;

    public UserQueryService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @PlatformCacheable(
        cacheNames = "user-profile",
        keyStrategy = CacheKeyStrategy.USER
    )
    public UserProfile findMyProfile() {

        String userId = getAuthenticatedUserId();

        return userRepository.findProfileById(userId)
                .orElseThrow(() ->
                        new RuntimeException("User profile not found"));
    }

    private String getAuthenticatedUserId() {
        return SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();
    }
}
```

The example's `getAuthenticatedUserId()` represents the application identity lookup. In production, use a stable, unique database user ID from the authenticated principal or JWT claims. Do not assume that `Authentication.getName()` is always a database ID.

The infrastructure's `USER` strategy should obtain the identity from the authenticated security context, rather than trusting a user ID supplied by the request.

### How user isolation works

Suppose two users request the same method:

```text
User A -> findMyProfile()
User B -> findMyProfile()
```

The generated keys must be different:

```text
product-service:user-profile::v1:<hash-for-user-A>
product-service:user-profile::v1:<hash-for-user-B>
```

The actual hash is generated by the shared key infrastructure.

This prevents User A from receiving User B's cached profile, provided the authenticated identity is correctly resolved and used consistently.

**Security rule:** Never implement user isolation by accepting an arbitrary `userId` from a request parameter or request body and trusting it as the cache identity. Authorization must be enforced independently of caching.

---

## 5. Tenant-specific caching

Use `TENANT` when your application serves multiple organizations or tenants.

Examples:

- Company settings
- Tenant-specific product catalogs
- Organization dashboards
- Tenant reports
- Organization-specific configuration

Conceptual usage:

```java
@PlatformCacheable(
    cacheNames = "tenant-settings",
    keyStrategy = CacheKeyStrategy.TENANT
)
public TenantSettings getSettings() {
    // Load settings for the authenticated tenant.
}
```

The `TENANT` strategy requires a tenant identity provider or equivalent tenant context.

Before enabling it, implement and validate:

1. How tenant identity is established.
2. How tenant identity is validated against the authenticated user.
3. How the key generator obtains the tenant ID.
4. How tenant-specific cache eviction uses the same identity.
5. How background jobs establish the correct tenant context.

Do not enable `TENANT` merely by adding the enum value. The identity provider and key-generation behavior must actually be implemented.

---

## 6. Evict cache after writes

For global data, clearing the entire cache region is a straightforward starting point.

```java
@Service
public class ProductCommandService {

    private final ProductRepository productRepository;

    public ProductCommandService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    @PlatformCacheEvict(
        cacheNames = "products",
        allEntries = true
    )
    public Product update(Long id, Product request) {

        Product product = productRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Product not found"));

        product.setName(request.getName());
        product.setPrice(request.getPrice());

        return productRepository.save(product);
    }
}
```

`allEntries = true` clears every entry in the `products` cache region.

This is suitable when the data is globally shared and the entire region can safely be invalidated.

### Important: user-specific eviction

Do not assume that `allEntries = true` clears only the current user's entry. It clears the entire cache region.

For user-specific data, targeted eviction is preferable.

The eviction key must match the original cached method's key exactly:

- Same cache name.
- Same key strategy.
- Same authenticated user identity.
- Same method key arguments.

For example, if the cached method generates its key from the authenticated user ID and no method arguments, an eviction method that includes an update request object will generate a different key unless the key-generation design explicitly accounts for that difference.

**Production recommendation:** For user-specific cache invalidation, implement a shared targeted eviction operation that accepts the same logical key components used by the cached read. Alternatively, extend the annotations with a supported explicit key-expression mechanism. Do not rely on different method signatures accidentally producing matching keys.

---

## 7. Transaction-safe cache invalidation

A successful service method invocation is not necessarily the same thing as a committed database transaction.

Consider this sequence:

```text
1. Update database record
2. Evict Redis entry
3. Database transaction fails
4. Database rolls back
```

The cache has been invalidated even though the database update did not commit.

That is not necessarily incorrect, because the next read can reload the database, but it can create unnecessary cache misses. More importantly, transaction ordering and concurrent reads can produce stale-cache problems.

For production use, define an explicit invalidation policy:

- Evict only after successful database commit.
- Use a transaction-aware cache integration or an after-commit event listener.
- For reliable cross-service invalidation, use an outbox pattern and a distributed event mechanism.

A local Spring application event is not automatically a distributed event.

Also, `beforeInvocation = false` means eviction occurs after the intercepted method invocation succeeds. It does not, by itself, guarantee that the surrounding database transaction has committed.

---

## 8. Manual caching with the Cache facade

Use the shared `Cache` facade when you need explicit control over cache reads, writes or eviction.

```java
@Service
public class ProductStatisticsService {

    private final Cache cache;

    public ProductStatisticsService(Cache cache) {
        this.cache = cache;
    }

    public ProductStatistics getOverview() {

        ProductStatistics cached = cache.get(
                "product-statistics",
                "overview",
                ProductStatistics.class
        );

        if (cached != null) {
            return cached;
        }

        ProductStatistics result = calculateStatistics();

        cache.put("product-statistics", "overview", result);

        return result;
    }

    private ProductStatistics calculateStatistics() {
        // Run database queries and calculations.
        return new ProductStatistics();
    }
}
```

Typical facade operations:

```java
// Read
Product product = cache.get(
        "products",
        productId,
        Product.class
);

// Write
cache.put("products", productId, product);

// Evict one entry
cache.evict("products", productId);

// Evict all entries in a cache
cache.evictAll("products");
```

Use the actual signatures in your project's `Cache.java`.

**Important:** These examples show the general facade usage. They do not automatically demonstrate user isolation. If the facade does not include the authenticated user or tenant identity in its key, do not use it for private user-specific or tenant-specific data until that capability is implemented.

---

## 9. Cache naming and service isolation

Use clear, stable cache names:

```text
products
users
user-profile
orders
tenant-settings
product-statistics
```

Use a unique service namespace:

```properties
spring.application.name=product-service
platform.cache.service-name=${spring.application.name}
```

A generated key may look like:

```text
product-service:products::v1:<generated-key>
product-service:user-profile::v1:<generated-key>
```

This separates cache namespaces between services.

The cache name separates different data regions, while the generated key separates individual entries within each region.

The service prefix is not an authorization boundary. Access to Redis must also be protected through network controls and Redis authentication/ACLs.

---

## 10. Production security requirements

Before caching private or tenant-specific data, verify the following:

- User identity comes from a validated authenticated principal.
- Tenant identity comes from a trusted tenant context.
- Cache keys cannot be manipulated by untrusted request data.
- Private data is never placed in a global cache region.
- Cache eviction uses the same identity and key components as cache lookup.
- Redis is not publicly exposed.
- Redis authentication and ACL permissions are configured.
- TLS is enabled when Redis traffic crosses an untrusted network.
- Sensitive values are not unnecessarily logged.
- Serialization is restricted to expected application types.
- Cache access failures follow an explicitly defined policy.

Caching is not an authorization mechanism. Every request must still pass normal authentication and authorization checks, even when the result is returned from Redis.

---

## 11. TTL and cache consistency

TTL controls how long an entry remains valid.

Example:

```properties
platform.cache.default-ttl=10m
platform.cache.ttl.products=30m
platform.cache.ttl.users=15m
platform.cache.ttl.orders=2m
```

TTL expiration does not proactively refresh the data.

The normal lifecycle is:

```text
Request
   |
   v
Check Redis
   |
   +---- Cache hit ----> Return cached result
   |
   +---- Cache miss ---> Query database
                            |
                            v
                       Store in Redis
                            |
                            v
                       Return result
```

Choose TTL based on:

- How frequently the data changes.
- How stale the application can tolerate the data becoming.
- Database query cost.
- Cache memory consumption.
- Business consistency requirements.

For highly sensitive or rapidly changing data, consider whether caching is appropriate at all.

---

## 12. Multi-instance and distributed environments

In a horizontally scaled application, multiple application instances should use the same intended Redis namespace and cache policy.

```text
             Client
               |
        Load Balancer
          /       \
         v         v
    App Instance  App Instance
         \         /
          \       /
             Redis
               |
           Database
```

Consider:

- Shared Redis infrastructure or a properly isolated Redis deployment.
- Consistent cache key generation across application instances.
- Consistent serialization configuration.
- Consistent TTL configuration.
- Distributed invalidation for changes originating in other services.
- Redis availability and recovery behavior.

A local in-memory event or local application cache cannot guarantee cross-instance invalidation.

---

## 13. Redis failure policy

Redis being unavailable does not automatically mean Spring will fall back to the database.

Define the intended behavior explicitly.

Possible policies:

| Policy | Behavior |
|---|---|
| Fail open | Attempt the database when cache operations fail |
| Fail closed | Fail the request when required cache operations fail |
| Degraded mode | Disable or bypass caching temporarily |
| Circuit breaker | Stop repeatedly calling an unhealthy Redis instance |

For ordinary read caching, fail-open behavior is often appropriate if the database can safely handle the additional load.

For critical distributed coordination or correctness-sensitive operations, do not treat Redis as an optional cache without evaluating the consequences.

Test the selected policy rather than assuming it exists.

---

## 14. Spring caching rules

- Use public methods for annotation-based caching.
- Invoke cached methods through Spring-managed beans.
- Avoid self-invocation: calling an annotated method from another method in the same class bypasses the normal proxy interceptor.
- Cache query results rather than every method.
- Identify every write operation that can make a cached result stale.
- Use transaction-safe invalidation.
- Choose TTL according to freshness requirements.
- Never use a global cache strategy for private user-specific data.
- Never use user-provided identity as a substitute for authenticated identity.
- Do not assume `allEntries = true` means current-user-only eviction.
- Do not assume a local Spring event invalidates caches in other services.
- Define and test Redis failure behavior.

---

## 15. Implementation checklist

When adding caching to a new business service:

1. Identify a read-heavy query that is safe to cache.
2. Decide whether its data is global, user-specific or tenant-specific.
3. Select the correct `CacheKeyStrategy`.
4. Verify the required key generator bean is registered.
5. Verify authentication or tenant identity resolution.
6. Add `@PlatformCacheable` to the public query method.
7. Configure a TTL for the cache region.
8. Identify all writes that can invalidate the cached data.
9. Implement matching targeted eviction or a suitable region invalidation policy.
10. Ensure invalidation is transaction-safe.
11. Test cache miss, cache hit, eviction and TTL expiration.
12. Test two different authenticated users to verify isolation.
13. Test tenant separation if applicable.
14. Test behavior when Redis is unavailable.
15. Verify Redis keys and service-specific namespaces.
16. Verify cross-instance invalidation where required.

---

## Recommended service convention

| Layer | Responsibility |
|---|---|
| Controller | HTTP handling; no direct Redis operations |
| Query service | Read operations and `@PlatformCacheable` |
| Command service | Write operations and cache invalidation |
| Security layer | Authenticated user and tenant identity |
| Complex workflow | Shared `Cache` facade when manual control is required |
| Shared cache infrastructure | Redis, key generation, serialization, TTL, metrics and eviction |
| Distributed messaging | Cross-service invalidation and event propagation |

**Remember:** Business services decide what should be cached. The shared infrastructure controls how it is cached, while security and transaction boundaries determine whether the cached data is safe and consistent.