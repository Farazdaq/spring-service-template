# Shared Job Infrastructure — Implementation and Usage Guide

## 1. Purpose

The `infrastructureShared/job` module defines the common contract for background jobs in the application.

A background job represents a unit of work that should be executed outside the current HTTP request lifecycle. Examples include:

- Generating an invoice after an order is placed.
- Sending a welcome email after registration.
- Resizing an uploaded image.
- Exporting a report.
- Synchronizing data with an external system.

The Job module defines **what a job looks like and how its handler is invoked**. It does not decide where jobs are stored, how they are scheduled, how workers retrieve them, or how retries are implemented. Those are responsibilities of the Queue infrastructure.

This separation is intentional:

- `job` defines execution contracts and runtime context.
- `queue` accepts, stores, dispatches, and manages background work.
- Business modules define their own job payloads and business handlers.

The architecture is a modular monolith with shared technical infrastructure. These packages do not imply that the application is split into microservices.

---

## 2. Responsibility boundaries

| Component | Owns |
|---|---|
| `infrastructureShared/job` | Job marker contract, handler contract, execution context |
| `infrastructureShared/queue` | Dispatching, persistence, worker coordination, retries, failure handling |
| Orders module | Invoice-generation job and invoice business logic |
| Notifications module | Email-notification job and notification business logic |
| Identity module | Identity-related background tasks and business rules |
| Filesystem infrastructure | Generic file storage and retrieval |

A useful rule is:

> Shared infrastructure owns the mechanism. The business module owns the meaning of the work.

For example, the shared Job module must not contain `GenerateInvoiceJob`, because invoice generation is an Orders business responsibility.

---

## 3. Package structure

Current Phase 2 structure:

```text
src/main/java/com/template/spring_service_template/
└── infrastructureShared/
    └── job/
        ├── contract/
        │   ├── PlatformJob.java
        │   └── PlatformJobHandler.java
        └── model/
            └── JobExecutionContext.java
```

### File responsibilities

| File | Responsibility |
|---|---|
| `PlatformJob.java` | Marker interface implemented by job payload types |
| `PlatformJobHandler.java` | Generic contract for executing one job type |
| `JobExecutionContext.java` | Runtime metadata supplied to a handler during execution |

This is the Phase 2 contract layer. Queue dispatching, database persistence, worker execution, and retry logic are separate future implementation phases.

---

## 4. PlatformJob

**Path**

```text
infrastructureShared/job/contract/PlatformJob.java
```

**Implementation**

```java
package com.template.spring_service_template.infrastructureShared.job.contract;

/**
 * Marker interface for all background jobs in the application.
 *
 * Implementations should contain data only.
 */
public interface PlatformJob {
}
```

### What is a marker interface?

A marker interface is an interface with no methods. Its purpose is to identify a type as belonging to a particular category.

When a class implements `PlatformJob`, it declares:

> This object represents a background job payload and can be handled by the application's job infrastructure.

The queue can use this common type to accept job payloads without knowing their business-specific classes in advance.

### Why should a job contain data only?

A job may be persisted and executed later, possibly after the application has restarted. The infrastructure therefore needs to serialize its data and reconstruct it when a worker processes it.

Good job payload:

```java
public record GenerateInvoiceJob(
        Long orderId
) implements PlatformJob {
}
```

Avoid putting these inside a job payload:

- Spring services or repositories.
- Database entity graphs.
- `InputStream` or open file handles.
- HTTP request or response objects.
- Passwords, access tokens, or other secrets.
- Large binary files.

Instead, store stable identifiers and small pieces of serializable data. The handler can load current business data through its injected services.

### Why use a record?

A Java record is useful for a data-only job because it provides:

- Immutable fields.
- A constructor.
- Accessor methods.
- `equals`, `hashCode`, and `toString`.

For example, `job.orderId()` retrieves the order identifier.

---

## 5. PlatformJobHandler

**Path**

```text
infrastructureShared/job/contract/PlatformJobHandler.java
```

**Implementation**

```java
package com.template.spring_service_template.infrastructureShared.job.contract;

import com.template.spring_service_template.infrastructureShared.job.model.JobExecutionContext;

/**
 * Executes a specific type of background job.
 *
 * @param <T> the job type handled by this implementation
 */
public interface PlatformJobHandler<T extends PlatformJob> {

    /**
     * Returns the exact job class handled by this handler.
     */
    Class<T> jobType();

    /**
     * Executes the background job.
     *
     * @param job the job data
     * @param context execution metadata
     * @throws Exception when execution fails
     */
    void handle(
            T job,
            JobExecutionContext context
    ) throws Exception;
}
```

### Why separate the job from its handler?

The job describes **what information is needed to perform the work**. The handler contains **the code that performs the work**.

For example:

```text
GenerateInvoiceJob
    |
    | orderId
    v
GenerateInvoiceJobHandler
    |
    | Injected Orders services
    v
Load order -> Generate invoice -> Store file
```

The job is data. The handler is executable application logic.

This separation is useful because:

1. The job payload can be persisted independently of the handler instance.
2. The handler can use Spring constructor injection.
3. Business logic remains inside the business module.
4. Queue infrastructure can locate a handler by job type.
5. A job can be retried without embedding service objects in its payload.

### Why does the handler have `jobType()`?

The queue needs a way to associate a stored job with the handler responsible for it.

For example:

```java
@Override
public Class<GenerateInvoiceJob> jobType() {
    return GenerateInvoiceJob.class;
}
```

The queue's handler registry can use this class as a lookup key.

The registry and dispatch mechanism will be implemented in the Queue integration phases. The contract alone does not execute a job.

### Why does `handle()` declare `throws Exception`?

Background work can fail because of database errors, network timeouts, unavailable external systems, or other runtime conditions.

The handler is allowed to report failure. The queue execution layer will later decide whether to retry, mark the job as failed, or move it to a failed-job state.

A handler should not silently swallow exceptions. If it catches an exception, it should either recover meaningfully or rethrow it so the execution infrastructure can observe the failure.

---

## 6. JobExecutionContext

**Path**

```text
infrastructureShared/job/model/JobExecutionContext.java
```

**Implementation**

```java
package com.template.spring_service_template.infrastructureShared.job.model;

import java.util.Objects;

/**
 * Runtime information about a background job execution.
 *
 * This object is created by the queue infrastructure.
 * It is not part of the job payload.
 */
public record JobExecutionContext(

        String jobId,

        int attempt,

        String correlationId,

        String tenantId

) {

    public JobExecutionContext {

        Objects.requireNonNull(
                jobId,
                "Job ID cannot be null"
        );

        if (jobId.isBlank()) {
            throw new IllegalArgumentException(
                    "Job ID cannot be blank"
            );
        }

        if (attempt < 1) {
            throw new IllegalArgumentException(
                    "Attempt must be at least 1"
            );
        }
    }
}
```

### What problem does it solve?

A job payload contains business input. The execution context contains information about the current attempt to execute that payload.

| Field | Meaning | Example |
|---|---|---|
| `jobId` | Unique identifier for the queued job | `job-8f2...` |
| `attempt` | Current execution attempt, starting at 1 | `2` |
| `correlationId` | Correlation identifier used to connect logs and operations | `req-12345` |
| `tenantId` | Tenant associated with the execution, if applicable | `tenant-42` |

The context is not the persisted business payload. The queue/provider constructs it when the job is executed.

### Why validate `jobId` and `attempt`?

A job execution must have an identifiable job ID and a valid attempt number.

- A null or blank job ID makes execution tracking and logging unreliable.
- An attempt below 1 is invalid because the first execution is attempt 1.

`correlationId` and `tenantId` are allowed to be null because not every job necessarily originates from a correlated HTTP request or belongs to a tenant. The application should define and enforce its tenant rules at the appropriate business/security boundary.

---

## 7. Example: implement a job in the Orders module

The following example demonstrates how a business module uses the shared contracts.

The job and handler below are illustrative business-module code. Add them when the Queue integration is ready to discover and execute handlers.

### 7.1 Create the job payload

**Path**

```text
modules/orders/application/jobs/GenerateInvoiceJob.java
```

```java
package com.template.spring_service_template.modules.orders.application.jobs;

import com.template.spring_service_template.infrastructureShared.job.contract.PlatformJob;

public record GenerateInvoiceJob(
        Long orderId
) implements PlatformJob {
}
```

The payload contains only the order identifier. It does not contain an Order entity, repository, PDF generator, or filesystem service.

### 7.2 Create the handler

**Path**

```text
modules/orders/application/jobs/GenerateInvoiceJobHandler.java
```

```java
package com.template.spring_service_template.modules.orders.application.jobs;

import com.template.spring_service_template.infrastructureShared.job.contract.PlatformJobHandler;
import com.template.spring_service_template.infrastructureShared.job.model.JobExecutionContext;
import org.springframework.stereotype.Component;

@Component
public class GenerateInvoiceJobHandler
        implements PlatformJobHandler<GenerateInvoiceJob> {

    @Override
    public Class<GenerateInvoiceJob> jobType() {
        return GenerateInvoiceJob.class;
    }

    @Override
    public void handle(
            GenerateInvoiceJob job,
            JobExecutionContext context
    ) throws Exception {

        // Business implementation will use injected Orders services.
        // Example sequence:
        //
        // 1. Load the order using job.orderId().
        // 2. Check whether an invoice already exists.
        // 3. Generate the invoice PDF.
        // 4. Store the PDF through infrastructureShared/filesystem.
        // 5. Save invoice metadata in the Orders module.

        System.out.println(
                "Generating invoice for order: " + job.orderId()
        );

        System.out.println(
                "Job ID: " + context.jobId()
        );

        System.out.println(
                "Execution attempt: " + context.attempt()
        );
    }
}
```

In production, inject application services through the handler constructor. Do not put business logic in `PlatformJob` or in the generic queue infrastructure.

### 7.3 Why the handler belongs to Orders

Invoice generation is an Orders business capability. Orders knows:

- What makes an order eligible for invoicing.
- Which order data belongs on an invoice.
- How invoice numbering works.
- Where invoice metadata is stored.
- Whether an invoice already exists.

The shared Job module should not know any of those rules.

---

## 8. How job dispatch will work

The contracts above do not yet provide a dispatch method. That belongs to the Queue module.

The intended usage will look conceptually like this:

```java
queue.enqueue(
        new GenerateInvoiceJob(orderId)
);
```

The future Queue implementation will:

1. Accept a `PlatformJob`.
2. Identify its job type.
3. Serialize its payload.
4. Persist the job using the configured storage provider.
5. Make it available to a worker.
6. Resolve the matching `PlatformJobHandler`.
7. Construct a `JobExecutionContext`.
8. Invoke the handler.
9. Record success or failure.
10. Apply retry rules when appropriate.

This is an architectural illustration, not a method that exists in the current Phase 2 implementation.

---

## 9. Execution lifecycle

```mermaid
flowchart TD
    A[Business module creates job] --> B[Queue accepts job]
    B --> C[Serialize job payload]
    C --> D[Persist job in database]
    D --> E[Worker claims job]
    E --> F[Resolve handler by job type]
    F --> G[Create execution context]
    G --> H[Invoke handler]
    H --> I{Execution successful?}
    I -->|Yes| J[Mark job succeeded]
    I -->|No| K{Retries remaining?}
    K -->|Yes| L[Schedule retry]
    L --> E
    K -->|No| M[Mark job failed]
```

The database-backed queue implementation is responsible for making this lifecycle durable and safe under concurrent workers. The Job contracts do not implement database locking, claiming, or retry scheduling themselves.

---

## 10. Important production design rules

### 10.1 Make handlers idempotent

A job may execute more than once. For example, a worker could finish an external operation but fail before recording success.

A retry must not accidentally:

- Generate duplicate invoices.
- Charge a customer twice.
- Create duplicate records.
- Send duplicate notifications where duplicates are unacceptable.

Use business-level uniqueness constraints, idempotency keys, and checks of existing business state.

### 10.2 Keep payloads small and version-compatible

A job can remain in the database across application deployments.

If a deployment changes a job's fields or class name, previously stored payloads may no longer deserialize correctly.

Practical rules:

- Prefer stable job class names.
- Avoid unnecessary payload fields.
- Introduce explicit payload versions when job formats need to evolve.
- Keep old payload compatibility during a transition where pending jobs may still exist.
- Avoid renaming or removing job classes without considering pending jobs.

### 10.3 Do not put secrets in job payloads

Job payloads are persisted. Never include passwords, access tokens, API secrets, or other credentials.

Store a safe identifier and retrieve sensitive information through the appropriate protected service when the job executes.

### 10.4 Handle tenant context deliberately

For tenant-aware jobs, the tenant identifier must be captured and validated at dispatch time. The worker must establish the correct tenant context before accessing tenant-owned data.

Do not assume that an HTTP request's thread-local tenant context automatically exists in a background worker.

### 10.5 Do not assume the HTTP request still exists

A background job may run seconds or hours after dispatch. It must not depend on:

- `HttpServletRequest`.
- An open HTTP session.
- Request-scoped beans.
- Thread-local state from the original request.

Pass the required safe values in the job payload or execution context.

---

## 11. Testing the Job contracts

At minimum, verify:

1. Each business job implements `PlatformJob`.
2. Each handler declares the correct `jobType()`.
3. The handler receives the expected payload.
4. The handler receives a valid execution context.
5. Handler failures propagate to the queue execution layer.
6. Invalid execution contexts are rejected.

The constructor validation in `JobExecutionContext` can be tested independently:

```java
import com.template.spring_service_template.infrastructureShared.job.model.JobExecutionContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JobExecutionContextTest {

    @Test
    void shouldCreateValidContext() {
        JobExecutionContext context =
                new JobExecutionContext(
                        "job-123",
                        1,
                        "request-123",
                        "tenant-1"
                );

        assertEquals("job-123", context.jobId());
        assertEquals(1, context.attempt());
    }

    @Test
    void shouldRejectBlankJobId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new JobExecutionContext(
                        " ",
                        1,
                        null,
                        null
                )
        );
    }

    @Test
    void shouldRejectInvalidAttempt() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new JobExecutionContext(
                        "job-123",
                        0,
                        null,
                        null
                )
        );
    }
}
```

Run:

```powershell
.\mvnw.cmd clean compile
.\mvnw.cmd test
```

---

## 12. Current implementation status

| Capability | Status |
|---|---|
| `PlatformJob` marker contract | Implemented in Phase 2 |
| `PlatformJobHandler` contract | Implemented in Phase 2 |
| `JobExecutionContext` | Implemented in Phase 2 |
| Business-specific job examples | Illustrative only |
| Job dispatching | Not implemented yet |
| Database persistence | Not implemented in the Job module |
| Worker execution | Not implemented yet |
| Handler registry | Not implemented yet |
| Retry and failure handling | Not implemented yet |

The Job module is deliberately small. It defines the language that business modules and queue infrastructure use to work together.

## 13. What comes next

**Phase 3 — `infrastructureShared/queue` contracts and public facade**

The next phase will define the API that business modules use to submit jobs, including a provider-independent `JobDispatcher` and the public queue facade.

After that, we will integrate the contracts with the database-backed JobRunr provider, so that a business module can enqueue a job and have a background worker execute its handler.
