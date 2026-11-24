# Shared Middleware: Implementation, SOA Integration, and Production Rollout

## 1. Purpose

The shared middleware module provides reusable HTTP infrastructure for
Spring Boot services. Its first responsibility is to establish request
context consistently so that requests can be logged and correlated
across independently deployed services.

The module is infrastructure, not business logic. Each service includes
and configures it independently.

The initial implementation covers:

-   A unique request ID for each HTTP request handled by a service.
-   A correlation ID that can be propagated across service-to-service
    calls.
-   Request context stored for the lifetime of the synchronous request.
-   MDC fields so logging frameworks can include IDs in log entries.
-   HTTP request logging.
-   Optional MVC request timing.

It does not, by itself, provide distributed tracing, asynchronous
context propagation, centralized log storage, or authentication of
upstream services.

------------------------------------------------------------------------

## 2. Request ID, Correlation ID, and Trace ID

These identifiers solve different problems.

  -----------------------------------------------------------------------
Identifier              Meaning                 Expected behavior
  ----------------------- ----------------------- -----------------------
`requestId`             Identifies one HTTP     A service generates a
request received by one new value for each
service                 incoming request

`correlationId`         Connects related        The same value is
requests across a       propagated between
business request        participating services
journey

`traceId`               Identifies a            OpenTelemetry tracing
distributed trace made  instrumentation
up of spans             propagates it
  -----------------------------------------------------------------------

Example: a request enters the API Gateway, calls Product Service, and
then Inventory Service.

``` text
Client
  |
  v
API Gateway
  requestId = gateway-001
  correlationId = flow-abc
  |
  v
Product Service
  requestId = product-017
  correlationId = flow-abc
  |
  v
Inventory Service
  requestId = inventory-009
  correlationId = flow-abc
```

Each service has its own request ID, while the correlation ID remains
the same throughout the request journey.

Do not use a correlation ID as a substitute for an OpenTelemetry trace
ID. A correlation ID is useful for application-level log searches; a
trace ID provides timing, parent-child relationships, and span-level
diagnostics.

------------------------------------------------------------------------

## 3. Module structure

A suitable structure for the current implementation is:

``` text
infrastructureShared/
└── middleware/
    ├── autoconfigure/
    │   └── MiddlewareAutoConfiguration.java
    ├── config/
    │   ├── MiddlewareSettings.java
    │   └── CorrelationIdRestClientConfiguration.java
    ├── properties/
    │   └── MiddlewareProperties.java
    ├── context/
    │   ├── RequestContext.java
    │   └── PlatformRequestContextHolder.java
    ├── filter/
    │   ├── RequestContextFilter.java
    │   └── RequestLoggingFilter.java
    ├── propagation/
    │   └── CorrelationIdResolver.java
    └── constants/
        └── MiddlewareHeaders.java
```

Responsibilities:

  -----------------------------------------------------------------------
Component                           Responsibility
  ----------------------------------- -----------------------------------
`MiddlewareProperties`              Central configuration under
`platform.middleware`

`RequestContext`                    Immutable data for the current
request

`PlatformRequestContextHolder`      Makes request context available on
the current thread

`CorrelationIdResolver`             Validates an incoming correlation
ID or generates one

`RequestContextFilter`              Creates request context, sets
response headers, populates MDC,
and cleans up

`RequestLoggingFilter`              Logs HTTP request completion and
duration

`RequestTimingInterceptor`          Measures Spring MVC handler
processing time

`MiddlewareAutoConfiguration`       Registers middleware beans and
servlet filters
  -----------------------------------------------------------------------

Keep authentication and authorization in the security module, rate
limiting in the rate-limit module, idempotency in guards, and
distributed tracing in the observability/tracing integration.

------------------------------------------------------------------------

## 4. How a request is processed

For a servlet-based Spring MVC service, the intended flow is:

``` text
Incoming HTTP request
        |
        v
RequestContextFilter
  - generates requestId
  - resolves correlationId
  - stores RequestContext
  - adds IDs to MDC
  - adds IDs to response headers
        |
        v
RequestLoggingFilter
  - starts duration measurement
        |
        v
Spring Security filter chain
        |
        v
Spring MVC DispatcherServlet
        |
        v
Controller -> Service
        |
        v
RestClient call (when a downstream service is needed)
  - interceptor reads the current correlationId
  - adds X-Correlation-ID to the outbound request
        |
        v
Downstream service receives the same correlationId
        |
        v
Response returns through filters
        |
        v
RequestLoggingFilter logs completion
        |
        v
RequestContextFilter clears ThreadLocal and MDC
```

The request-context filter should run before the logging filter so the
logging filter can read the IDs. If the logging filter must log security
rejections, it must wrap the Spring Security filter chain (that is, it
must be registered before the security proxy in the servlet filter
chain).

Filter order is affected by the application's other servlet filters.
Verify the actual order in an integration test; do not rely only on the
numeric order values.

A typical intended order is:

``` java
requestContextRegistration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
requestLoggingRegistration.setOrder(Ordered.HIGHEST_PRECEDENCE + 20);
```

Spring Security's servlet filter proxy is commonly registered later than
these values, but confirm the effective order in the running
application.

------------------------------------------------------------------------

## 5. Configuration

Example `application.yml`:

``` yaml
platform:
  middleware:
    enabled: true

    request-id:
      enabled: true
      header-name: X-Request-ID

    correlation-id:
      enabled: true
      header-name: X-Correlation-ID

    logging:
      enabled: true
      include-query-string: false

    timing:
      enabled: false
      include-response-header: false
      response-header-name: X-Response-Time-Ms
```

The exact property names must match the fields implemented in
`MiddlewareProperties`. If the current class does not yet contain a
`correlation-id` property, either add it or keep the correlation header
name as a constant in `MiddlewareHeaders`. Do not add YAML properties
that the code does not bind or use.

For production, keep query-string logging disabled unless sensitive
query parameters are reliably redacted. Query strings can contain
tokens, personal data, and other secrets.

Response timing headers are optional. Enable them only if exposing
timing information to clients is acceptable.

------------------------------------------------------------------------

## 6. Correlation ID trust and security

An HTTP header is untrusted input. Validating its character set and
length prevents malformed values from entering logs and response
headers, but validation does not prove who supplied the value.

Recommended policy:

1.  The public edge (API Gateway or ingress) creates a correlation ID
    for external requests.
2.  The gateway removes or overwrites any client-supplied correlation
    header before forwarding the request.
3.  Internal services accept the correlation header only from trusted
    network paths or authenticated internal callers.
4.  Services validate the value's format and length.
5.  If the value is absent or invalid, the service generates a new
    correlation ID.
6.  Services return the correlation ID in the response so it can be used
    for support and diagnostics.

Do not use correlation IDs for authorization, tenant identity, user
identity, or access control. They are diagnostic identifiers, not
security credentials.

If services are directly reachable from untrusted networks, enforce
gateway-only access or authenticate internal service calls. A regex
check alone is not a trust boundary.

------------------------------------------------------------------------

## 7. Independent use by each service

The shared module is reusable, but each independently deployed service
must include, configure, and verify it.

Example:

``` text
API Gateway
  └── shared-middleware dependency
  └── its own application.yml

Product Service
  └── shared-middleware dependency
  └── its own application.yml

Inventory Service
  └── shared-middleware dependency
  └── its own application.yml

Order Service
  └── shared-middleware dependency
  └── its own application.yml
```

Each service:

-   Has its own deployment, configuration, logs, and health checks.
-   Generates its own request ID.
-   Propagates the same correlation ID when calling another service.
-   Can enable or disable optional middleware features independently.
-   Must use compatible versions of the shared library.
-   Must test the middleware in its own application context.

A shared library does not automatically configure services merely
because the source code exists in a repository. Each service must depend
on the library and have auto-configuration discovery configured
correctly.

### If the code is currently inside one service repository

While the code lives under the application's component-scan root, Spring
Boot may discover its configuration through component scanning. That is
convenient for development but is not yet a separately reusable library.

### When extracting it into a shared JAR or starter

A production-ready approach is to publish a versioned internal artifact,
for example:

``` text
com.template.platform:platform-middleware-spring-boot-starter:1.0.0
```

The consuming service adds that dependency through Maven. For Spring
Boot auto-configuration, use the Boot auto-configuration mechanism and
register the configuration class in:

``` text
META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports
```

The file contains the fully qualified name of the auto-configuration
class, one class name per line. Use the auto-configuration conventions
and conditions appropriate to the Spring Boot version used by the
project.

Do not assume component scanning will discover configuration packaged in
an unrelated library package.

------------------------------------------------------------------------

## 8. Service-to-service propagation

The inbound servlet filter establishes context for the current service.
It does not automatically add headers to outbound HTTP calls. Outbound
propagation must be implemented for the HTTP client actually used by the
service.

The implementation below supports Spring's synchronous `RestClient`.

### 8.1 Expose the correlation ID from the request context holder

`PlatformRequestContextHolder` must expose the correlation ID stored in
the current `RequestContext`. The record accessor `correlationId()` is
generated automatically by Java.

```java
package com.template.spring_service_template.infrastructureShared.middleware.context;

public final class PlatformRequestContextHolder {

    private static final ThreadLocal<RequestContext> CONTEXT =
            new ThreadLocal<>();

    private PlatformRequestContextHolder() {
    }

    public static void set(RequestContext context) {
        CONTEXT.set(context);
    }

    public static RequestContext get() {
        return CONTEXT.get();
    }

    public static String getRequestId() {
        RequestContext context = CONTEXT.get();
        return context != null ? context.requestId() : null;
    }

    public static String getCorrelationId() {
        RequestContext context = CONTEXT.get();
        return context != null ? context.correlationId() : null;
    }

    public static void clear() {
        CONTEXT.remove();
    }
}
```

The `RequestContextFilter` must call `PlatformRequestContextHolder.set(...)`
before controller/service code runs and call `clear()` in its `finally`
block. The outbound interceptor can read the context only while the
synchronous request is executing on that same thread.

### 8.2 Create the RestClient interceptor

Create:

`infrastructureShared/middleware/propagation/CorrelationIdPropagationInterceptor.java`

```java
package com.template.spring_service_template.infrastructureShared.middleware.propagation;

import com.template.spring_service_template.infrastructureShared.middleware.context.PlatformRequestContextHolder;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

public class CorrelationIdPropagationInterceptor
        implements ClientHttpRequestInterceptor {

    private static final String CORRELATION_ID_HEADER =
            "X-Correlation-ID";

    @Override
    public ClientHttpResponse intercept(
            HttpRequest request,
            byte[] body,
            ClientHttpRequestExecution execution
    ) throws IOException {

        String correlationId =
                PlatformRequestContextHolder.getCorrelationId();

        if (correlationId != null && !correlationId.isBlank()) {
            request.getHeaders().set(
                    CORRELATION_ID_HEADER,
                    correlationId
            );
        }

        return execution.execute(request, body);
    }
}
```

The interceptor does not generate a new ID for each internal HTTP call.
It forwards the ID established by the inbound request context. If there
is no current request context (for example, a standalone scheduled task),
this implementation does not add a correlation header.

### 8.3 Register a reusable RestClient

Create:

`infrastructureShared/middleware/config/CorrelationIdRestClientConfiguration.java`

```java
package com.template.spring_service_template.infrastructureShared.middleware.config;

import com.template.spring_service_template.infrastructureShared.middleware.propagation.CorrelationIdPropagationInterceptor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(RestClient.class)
public class CorrelationIdRestClientConfiguration {

    @Bean(name = "platformRestClient")
    @ConditionalOnMissingBean(name = "platformRestClient")
    public RestClient platformRestClient(RestClient.Builder builder) {
        return builder
                .requestInterceptor(
                        new CorrelationIdPropagationInterceptor()
                )
                .build();
    }
}
```

Import this configuration from the existing
`MiddlewareAutoConfiguration`:

```java
@Import({
    MiddlewareSettings.class,
    CorrelationIdRestClientConfiguration.class
})
```

If `@Import` already exists, extend its existing class list rather than
adding a duplicate annotation. Keep the existing conditions on the
middleware auto-configuration. Spring Boot provides `RestClient.Builder`
when its RestClient auto-configuration and required web dependencies are
available; verify that the builder bean exists in each consuming service.

The bean is named `platformRestClient`. Inject it with
`@Qualifier("platformRestClient")`. The
`@ConditionalOnMissingBean` condition allows an application to provide
its own bean with that name; if it does, that application must include
equivalent correlation propagation behavior.

### 8.4 Use the configured client in a downstream service client

Example `PaymentClient` in an Order Service:

```java
package com.template.spring_service_template.orders.client;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class PaymentClient {

    private final RestClient restClient;

    public PaymentClient(
            @Qualifier("platformRestClient") RestClient restClient
    ) {
        this.restClient = restClient;
    }

    public String processPayment() {
        return restClient.post()
                .uri("http://localhost:8081/api/payments")
                .retrieve()
                .body(String.class);
    }
}
```

The business client does not manually set `X-Correlation-ID`. The
configured `RestClient` invokes the interceptor for each outgoing request.

### 8.5 End-to-end verification

Assume Order Service runs on port `8080` and Payment Service runs on
port `8081`.

Send a request to Order Service:

```http
POST /api/orders HTTP/1.1
Host: localhost:8080
X-Correlation-ID: order-flow-2026-001
```

When Order Service calls Payment Service using `platformRestClient`, the
outbound request should contain:

```http
POST /api/payments HTTP/1.1
Host: localhost:8081
X-Correlation-ID: order-flow-2026-001
```

Payment Service's `RequestContextFilter` reads the incoming header and
stores the same correlation ID in its own request context. It generates
a new request ID for its own request.

Expected identifiers:

| Service | Request ID | Correlation ID |
|---|---|---|
| Order Service | `req-A` | `order-flow-2026-001` |
| Payment Service | `req-B` | `order-flow-2026-001` |

For a proper integration test, run both service contexts (or use a mock
HTTP server), invoke the Order Service endpoint, and assert that the
outbound Payment Service request contains the expected header. Also test
that a request with no current context does not inherit an ID from a
previous request.

### 8.6 Scope and limitations

This implementation covers only calls made through the configured
`platformRestClient` bean. It does not automatically cover:

- `RestTemplate` instances.
- `WebClient` instances.
- OpenFeign clients.
- Directly constructed `RestClient` instances that do not use this
  configuration.
- Kafka, RabbitMQ, scheduled tasks, or asynchronous execution.

Add a client-specific interceptor/filter for each HTTP client in use.
Do not assume that registering a `RestClient` interceptor covers other
client libraries.

The implementation relies on the synchronous servlet request's
`ThreadLocal` context. It is appropriate when the outbound call runs on
the same thread as the inbound request. It will not automatically work
when the call moves to `@Async`, an executor thread, or a reactive
pipeline. Those execution models need explicit context propagation.

For a scheduled task or message consumer with no inbound HTTP request,
define a separate policy: create a new correlation ID at the job/message
boundary and propagate it through that operation. Do not silently reuse
a previous request's ID.

--------------------------------------------------------------------------

## 9. Production rollout, service by service

Do not enable the middleware everywhere at once without testing. Roll it
out incrementally.

### Stage 1 --- Build and verify the shared module

-   Compile the module.
-   Add unit tests for correlation ID validation and generation.
-   Test that a request gets a request ID and correlation ID.
-   Test that missing and malformed correlation IDs are handled safely.
-   Test that `ThreadLocal` and MDC values are removed after both
    successful and exceptional requests.
-   Test that security-rejected requests are logged if that is a
    requirement.
-   Verify that response headers are present on normal and error
    responses.

Acceptance criteria: no context leakage between requests, no malformed
ID accepted, and no sensitive data written to logs.

### Stage 2 --- Deploy to one low-risk service

Choose a service with low traffic and limited dependencies.

-   Add the shared dependency.
-   Enable request IDs and correlation IDs.
-   Enable structured request logging.
-   Keep query-string logging disabled.
-   Verify logs and response headers in the deployed environment.
-   Check latency, error rate, and log volume.

Do not change business behavior as part of this rollout.

### Stage 3 --- Integrate the API Gateway

-   Configure the gateway to create or overwrite the correlation ID at
    the trusted edge.
-   Forward the header to downstream services.
-   Confirm that the first service and gateway logs show the same
    correlation ID.
-   Confirm that arbitrary client-provided values cannot be used to
    spoof trusted correlation context.

### Stage 4 --- Add propagation to downstream services

Roll out to one downstream service at a time.

For each service:

1.  Add the same compatible middleware dependency.
2.  Enable request context.
3.  Configure outbound HTTP client propagation.
4.  Test a real request path through the service.
5.  Search logs using one correlation ID and confirm the entire request
    path is visible.
6.  Monitor service health before moving to the next service.

### Stage 5 --- Add distributed tracing

Adopt Micrometer Tracing with an OpenTelemetry bridge and an OTLP
exporter compatible with your observability backend.

-   Instrument inbound and outbound requests.
-   Propagate W3C Trace Context (`traceparent`).
-   Export spans to your tracing backend.
-   Correlate logs with trace and span IDs where supported.
-   Set sampling appropriately for production traffic.

Keep correlation IDs and trace IDs as separate fields.

### Stage 6 --- Extend beyond synchronous HTTP

Only after HTTP propagation is reliable:

-   Add context propagation for `@Async` and executor tasks.
-   Add correlation metadata to Kafka/RabbitMQ messages.
-   Restore context in event listeners and job workers.
-   Ensure cleanup after each task.
-   Use context-propagation support appropriate to the execution model.

------------------------------------------------------------------------

## 10. Production checklist

### Correctness

-   [ ] Every inbound HTTP request receives a service-specific request
    ID.
-   [ ] Correlation ID is preserved across trusted service-to-service
    calls made through each configured HTTP client.
-   [ ] Outbound RestClient calls use `platformRestClient` or an
    equivalent interceptor.
-   [ ] A request with no current context cannot inherit a previous
    request's correlation ID.
-   [ ] Missing or invalid correlation IDs are replaced with generated
    IDs.
-   [ ] IDs are included in structured logs.
-   [ ] ThreadLocal and MDC are cleared in `finally`.
-   [ ] Error and security-rejection paths are tested.
-   [ ] Async and messaging paths have explicit propagation where
    required.

### Security and privacy

-   [ ] Gateway overwrites untrusted incoming correlation headers.
-   [ ] Internal service access is authenticated or network-restricted.
-   [ ] Correlation IDs are never used as authorization credentials.
-   [ ] Authorization headers, cookies, tokens, and request bodies are
    not logged.
-   [ ] Query strings are not logged by default.
-   [ ] Log retention and access controls are configured.

### Reliability and operations

-   [ ] Each service pins a compatible shared-library version.
-   [ ] Middleware can be disabled through configuration where
    appropriate.
-   [ ] Filter order is verified in integration tests.
-   [ ] Log volume and request latency are monitored.
-   [ ] Deployment is incremental and has a rollback plan.
-   [ ] Trace sampling and telemetry exporter failure behavior are
    configured.

------------------------------------------------------------------------

## 11. Important implementation limitations

The current `PlatformRequestContextHolder` uses `ThreadLocal`. This is
appropriate for a synchronous servlet request, provided it is always
cleared. It does not automatically propagate context to:

-   `@Async` methods.
-   Executor or thread-pool tasks.
-   Reactive pipelines.
-   Scheduled jobs.
-   Kafka or RabbitMQ listeners.

Do not read a request's ThreadLocal from a different thread and expect
it to be populated. Add explicit context propagation for each
asynchronous execution model.

Also note:

-   `RequestLoggingFilter` measures the duration of its filter-chain
    scope, not necessarily database time or a complete distributed
    request.
-   `RequestTimingInterceptor` measures MVC handler processing and is
    not the same as total HTTP duration.
-   A response header set after the response is committed may not reach
    the client.
-   A correlation ID connects logs but does not provide span timing or
    service dependency visualization.
-   A shared middleware library must be compatible with the servlet
    stack. It is not automatically suitable for WebFlux applications.

------------------------------------------------------------------------

## 12. Recommended next implementation steps

For this project, the recommended sequence is:

1.  Finish and test `RequestContext`, `CorrelationIdResolver`, and
    `RequestContextFilter`.
2.  Correct and verify filter registration order.
3.  Add outbound propagation for the HTTP client actually used by the
    services. For synchronous RestClient calls, register and use the
    `platformRestClient` bean with
    `CorrelationIdPropagationInterceptor`.
4.  Verify propagation with an end-to-end or mock-server integration
    test.
5.  Package the module as a versioned internal Spring Boot starter.
6.  Roll it out to one service, then the gateway and downstream
    services.
7.  Add Micrometer Tracing and OpenTelemetry.
8.  Add asynchronous and message-broker context propagation.

The key production principle is: **share the implementation, but
configure, deploy, test, and monitor it independently in every
service.**
