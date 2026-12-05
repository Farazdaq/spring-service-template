# Shared Queue Infrastructure — Implementation and Usage Guide

## 1. Purpose

The `infrastructureShared/queue` module provides a common API for submitting background jobs without making business modules depend directly on a queue provider.

The current implementation uses JobRunr with relational database storage through the application's Spring-managed `DataSource`. The application already uses MySQL (`loyaltyrewardsdb`), so JobRunr can persist its job records in that database rather than requiring a separate Redis or RabbitMQ deployment.

The architecture separates three responsibilities:

- `infrastructureShared/job` defines the job and handler contracts.
- `infrastructureShared/queue` defines the dispatch API and integrates a provider.
- Business modules define their own job payloads and handlers.

This is a modular-monolith design. It does not require business modules to become separate microservices.

> Implementation status: this guide documents the Phase 3 and Phase 4 code supplied in this conversation. The JobRunr integration must still be compiled and exercised against the exact dependency version in the project before it is treated as verified production code. In particular, validate the JobRunr scheduling API, execution-context injection, and Jackson 3 integration against the actual Maven build.

---

## 2. What problem does a queue solve?

Suppose a customer places an order. The application must:

1. Save the order.
2. Generate an invoice PDF.
3. Store the invoice.
4. Send a confirmation email.

Saving the order is part of the immediate business operation. Generating a PDF and sending an email may take longer and can often happen in the background.

A queue allows the application to submit work and let a worker execute it later.

The HTTP request can finish after the order is saved and the background work is accepted. The worker processes the queued job independently of the original HTTP request.

A queue is not a replacement for business logic. It is a mechanism for scheduling and executing work.

---

## 3. Architecture and ownership

```text
Business modules
  Orders / Identity / Notifications / Products
       |
       | submit a PlatformJob through JobDispatcher
       v
infrastructureShared/queue
  JobDispatcher
  JobOptions
  JobRunrJobDispatcher
  PlatformJobHandlerRegistry
  PlatformJobExecutor
       |
       v
JobRunr
  scheduling / persistence / workers / retries
       |
       v
MySQL: loyaltyrewardsdb
  JobRunr-managed storage tables
```

Ownership rules:

| Component | Responsibility |
|---|---|
| Business module | Defines the business task and its handler |
| Job module | Defines common job and handler contracts |
| Queue module | Defines how jobs are submitted |
| JobRunr provider | Adapts the queue API to JobRunr |
| JobRunr storage | Persists job execution records |
| Worker | Executes submitted work |
| Filesystem infrastructure | Stores generated files |
| Security infrastructure | Supplies or validates security context where required |

For example, Orders owns invoice-generation rules. The queue does not know what an invoice is.

---

## 4. Package structure

The current Queue package:

```text
src/main/java/com/template/spring_service_template/
└── infrastructureShared/
    └── queue/
        ├── contract/
        │   └── JobDispatcher.java
        ├── model/
        │   └── JobOptions.java
        └── provider/
            └── jobrunr/
                ├── PlatformJobHandlerRegistry.java
                ├── PlatformJobExecutor.java
                └── JobRunrJobDispatcher.java
```

The Job contracts used by Queue are in:

```text
infrastructureShared/
└── job/
    ├── contract/
    │   ├── PlatformJob.java
    │   └── PlatformJobHandler.java
    └── model/
        └── JobExecutionContext.java
```

### Responsibilities

| File | Responsibility |
|---|---|
| `JobDispatcher.java` | Provider-independent API used by business modules |
| `JobOptions.java` | Delay, correlation ID, and tenant ID options |
| `PlatformJobHandlerRegistry.java` | Finds handlers and serializes/deserializes job payloads |
| `PlatformJobExecutor.java` | Builds execution context and invokes the registry |
| `JobRunrJobDispatcher.java` | Adapts `JobDispatcher` calls to JobRunr |

---

## 5. JobDispatcher — the public queue contract

**Path**

```text
infrastructureShared/queue/contract/JobDispatcher.java
```

```java
package com.template.spring_service_template.infrastructureShared.queue.contract;

import com.template.spring_service_template.infrastructureShared.job.contract.PlatformJob;
import com.template.spring_service_template.infrastructureShared.queue.model.JobOptions;

public interface JobDispatcher {

    String enqueue(PlatformJob job);

    String enqueue(
            PlatformJob job,
            JobOptions options
    );
}
```

Business modules depend on this interface, not on `JobScheduler` or another provider-specific class.

### Why is this important?

The Orders module should not need to know whether jobs are stored by JobRunr, RabbitMQ, or another implementation.

This is dependency inversion:

```text
Orders module ---> JobDispatcher interface
                         ^
                         |
              JobRunrJobDispatcher
```

The business module depends on an abstraction. The provider implements that abstraction.

The returned `String` is the identifier assigned to the submitted job. It can be logged or stored as a reference when appropriate. It is not automatically an order ID or invoice ID.

---

## 6. JobOptions — dispatch configuration

**Path**

```text
infrastructureShared/queue/model/JobOptions.java
```

```java
package com.template.spring_service_template.infrastructureShared.queue.model;

import java.time.Duration;

public record JobOptions(
        Duration delay,
        String correlationId,
        String tenantId
) {

    public JobOptions {
        if (delay == null) {
            delay = Duration.ZERO;
        }

        if (delay.isNegative()) {
            throw new IllegalArgumentException(
                    "Job delay cannot be negative"
            );
        }
    }

    public static JobOptions immediate() {
        return new JobOptions(Duration.ZERO, null, null);
    }

    public static JobOptions delayed(Duration delay) {
        return new JobOptions(delay, null, null);
    }

    public JobOptions withCorrelationId(String correlationId) {
        return new JobOptions(delay, correlationId, tenantId);
    }

    public JobOptions withTenantId(String tenantId) {
        return new JobOptions(delay, correlationId, tenantId);
    }

    public boolean isDelayed() {
        return !delay.isZero();
    }
}
```

### Field meanings

| Field | Purpose |
|---|---|
| `delay` | How long to wait before the job becomes eligible to run |
| `correlationId` | Connects job logs to the originating operation |
| `tenantId` | Identifies the tenant whose data the job concerns |

`JobOptions` is immutable. Methods such as `withTenantId()` return a new options object rather than modifying the existing one.

A tenant ID in options is metadata, not proof of authorization. The worker must validate and establish the correct tenant context before accessing tenant-owned data.

---

## 7. PlatformJobHandlerRegistry — finding the correct handler

**Path**

```text
infrastructureShared/queue/provider/jobrunr/PlatformJobHandlerRegistry.java
```

The registry receives Spring-managed beans implementing `PlatformJobHandler<?>`.

For example:

```java
@Component
public class GenerateInvoiceJobHandler
        implements PlatformJobHandler<GenerateInvoiceJob> {
    // ...
}
```

Spring injects the available handlers as a list. The registry builds a map:

```text
com.example.orders.GenerateInvoiceJob
    -> GenerateInvoiceJobHandler

com.example.identity.SendWelcomeEmailJob
    -> SendWelcomeEmailJobHandler
```

### Why use a registry?

Without a registry, the executor could become a large collection of `if/else` statements or switches for every business job type.

The registry uses the declared `jobType()` as a lookup key and rejects duplicate handlers for the same job class.

### Serialization

The registry serializes the job payload into JSON before dispatch and reconstructs it when the worker executes it.

The persisted type name is checked against the registered handler map. The implementation should not load arbitrary class names from stored data using unrestricted reflection.

### Jackson version note

The project uses Jackson 3 (`tools.jackson.databind.ObjectMapper`) according to its current dependency setup. Keep the import consistent with the actual Spring Boot 4 Jackson configuration. Do not mix Jackson 2 and Jackson 3 `ObjectMapper` types.

---

## 8. PlatformJobExecutor — the execution bridge

**Path**

```text
infrastructureShared/queue/provider/jobrunr/PlatformJobExecutor.java
```

The executor is the bridge between JobRunr and the application's own job contracts.

Its responsibilities are:

1. Receive the persisted job type and JSON payload.
2. Obtain the actual JobRunr job ID and retry information.
3. Construct the application's `JobExecutionContext`.
4. Ask the registry to reconstruct the payload and invoke its handler.

The business handler receives `JobExecutionContext`, not JobRunr's `JobContext`. This prevents business code from depending directly on JobRunr.

### Execution context

The application context contains:

| Field | Meaning |
|---|---|
| `jobId` | Provider execution identifier |
| `attempt` | Current attempt number, starting at 1 |
| `correlationId` | Original correlation metadata, if supplied |
| `tenantId` | Tenant metadata, if supplied |

The precise retry-count conversion must be checked against the JobRunr version in use. A provider's retry counter may represent retries already performed rather than a one-based attempt number.

---

## 9. JobRunrJobDispatcher — provider adapter

**Path**

```text
infrastructureShared/queue/provider/jobrunr/JobRunrJobDispatcher.java
```

This class implements the public `JobDispatcher` interface.

Its general workflow is:

1. Validate the job and options.
2. Verify that a handler is registered.
3. Serialize the job payload.
4. Submit the execution request to JobRunr.
5. Return the JobRunr job ID.

The immediate operation uses JobRunr's enqueue operation. The delayed operation uses its scheduling operation with a future execution time.

The adapter is the only class in this flow that should know about JobRunr scheduling APIs.

### Important provider API verification

The code supplied in Phase 4 used `JobContext.Null` in the scheduling lambda. JobRunr APIs differ by version and by whether the job is expressed as a lambda, a service method reference, or a JobRunr job builder.

Before relying on that exact code, confirm that the selected JobRunr version supports the method signature and context-injection pattern. If Maven reports a mismatch, adapt the provider implementation to the actual API rather than changing the provider-independent contracts.

Also ensure the scheduled invocation refers to a Spring-managed executor method. Do not accidentally serialize a live executor instance, service, repository, or other Spring bean into the job payload.

---

## 10. Database-backed storage

The application uses MySQL:

```text
Database: loyaltyrewardsdb
```

The JobRunr Spring Boot starter can use the application's configured `DataSource` for relational storage.

Conceptually:

```text
JobDispatcher
     |
     v
JobRunr
     |
     v
MySQL DataSource
     |
     v
JobRunr-managed tables
```

JobRunr manages its own persistence schema and job records. Do not create a second custom jobs table unless there is a specific requirement that JobRunr's storage does not satisfy.

The database records support persistence of job state across application restarts. Actual durability still depends on correct database configuration, transaction behavior, storage availability, and worker configuration.

### Do not confuse these tables with business records

An Orders invoice record belongs to the Orders module. A JobRunr execution record belongs to the job infrastructure.

The job record tracks execution. It is not a substitute for the business record that says an invoice exists.

---

## 11. Configuration

The Phase 1 configuration added these properties to `application.properties`:

```properties
# Job scheduler
jobrunr.job-scheduler.enabled=true

# Background worker server
jobrunr.background-job-server.enabled=true

# Development worker configuration
jobrunr.background-job-server.worker-count=2
jobrunr.background-job-server.poll-interval-in-seconds=5

# Retry configuration
jobrunr.jobs.default-number-of-retries=5
jobrunr.jobs.retry-back-off-time-seed=3

# Retention
jobrunr.jobs.delete-succeeded-jobs-after=36h
jobrunr.jobs.permanently-delete-deleted-jobs-after=72h

# Dashboard disabled until secured
jobrunr.dashboard.enabled=false
```

Check the exact property names against the JobRunr version and starter being used. Configuration property names can change between versions.

For development, two workers are a conservative starting point. Production worker counts should be chosen based on CPU, database capacity, workload, and job duration.

Do not expose a job dashboard publicly without authentication and authorization.

---

## 12. Usage example: Orders module

This section shows how a business module should use the queue.

### 12.1 Define the job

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

The payload contains the order ID, not an Order entity or service.

### 12.2 Define the handler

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

        // Inject and use Orders application services here.
        // 1. Load the order.
        // 2. Check whether an invoice already exists.
        // 3. Generate the PDF.
        // 4. Store it using shared filesystem infrastructure.
        // 5. Save invoice metadata in Orders.

        System.out.println("Order ID: " + job.orderId());
        System.out.println("Job ID: " + context.jobId());
        System.out.println("Attempt: " + context.attempt());
    }
}
```

In real code, use constructor injection for the Orders application services. The example's `System.out.println` calls are only placeholders.

### 12.3 Submit the job from an application service

```java
package com.template.spring_service_template.modules.orders.application;

import com.template.spring_service_template.infrastructureShared.queue.contract.JobDispatcher;
import com.template.spring_service_template.modules.orders.application.jobs.GenerateInvoiceJob;
import org.springframework.stereotype.Service;

@Service
public class OrderApplicationService {

    private final JobDispatcher jobDispatcher;

    public OrderApplicationService(JobDispatcher jobDispatcher) {
        this.jobDispatcher = jobDispatcher;
    }

    public String requestInvoice(Long orderId) {
        return jobDispatcher.enqueue(
                new GenerateInvoiceJob(orderId)
        );
    }
}
```

This code expresses the desired application-facing usage. It will work once the JobRunr adapter compiles, is registered as the `JobDispatcher` bean, and the worker can invoke the executor.

---

## 13. Usage examples

### Immediate execution

```java
String jobId = jobDispatcher.enqueue(
        new GenerateInvoiceJob(orderId)
);
```

### Delayed execution

```java
String jobId = jobDispatcher.enqueue(
        new SendPaymentReminderJob(orderId),
        JobOptions.delayed(Duration.ofMinutes(30))
);
```

### Correlation ID

```java
JobOptions options = JobOptions.immediate()
        .withCorrelationId(correlationId);

String jobId = jobDispatcher.enqueue(
        new GenerateInvoiceJob(orderId),
        options
);
```

### Tenant context

```java
JobOptions options = JobOptions.immediate()
        .withTenantId(tenantId);

String jobId = jobDispatcher.enqueue(
        new GenerateInvoiceJob(orderId),
        options
);
```

The tenant ID must be validated and re-established by the worker before business data is accessed. Merely placing it in the job options does not establish a security context.

---

## 14. Execution lifecycle

```mermaid
flowchart TD
    A[Business module creates job] --> B[JobDispatcher]
    B --> C[Validate registered handler]
    C --> D[Serialize payload]
    D --> E[JobRunr persists job]
    E --> F[Worker claims job]
    F --> G[PlatformJobExecutor]
    G --> H[PlatformJobHandlerRegistry]
    H --> I[Deserialize payload]
    I --> J[Build JobExecutionContext]
    J --> K[Business handler executes]
    K --> L{Success?}
    L -->|Yes| M[JobRunr records success]
    L -->|No| N[JobRunr retry/failure policy]
```

The worker and JobRunr manage execution state. The business handler performs the business operation.

---

## 15. Reliability and production considerations

### 15.1 Idempotency

A job may execute more than once. For example, a handler may complete an external action and then fail before JobRunr records successful completion.

Make business handlers idempotent.

Examples:

- Check whether an invoice already exists before generating another.
- Use a unique payment-operation key before charging.
- Use notification deduplication keys where duplicate messages are unacceptable.
- Add appropriate database unique constraints.

Do not assume that a queue guarantees exactly-once business effects.

### 15.2 Transaction boundaries and the outbox pattern

A common failure scenario:

1. The Orders transaction saves an order.
2. The application attempts to enqueue an invoice job.
3. The database transaction commits, but the job submission fails.

The order exists, but the job was never submitted.

For critical business workflows, consider a transactional outbox:

1. Save the order and an outbox event in the same database transaction.
2. A publisher reads pending outbox records.
3. The publisher dispatches jobs or events.
4. Mark the outbox record as published after successful dispatch.
5. Retry unpublished records.

The outbox closes the gap between committing business state and publishing background work. It is a separate reliability feature, not implemented by the current Queue phases.

### 15.3 Job payload evolution

Pending jobs can survive application deployments. Avoid incompatible changes to job classes and their serialized fields.

- Keep job class names stable.
- Use small payloads.
- Add explicit versions when necessary.
- Plan migrations for old pending payloads.
- Avoid deleting or renaming a job class while old records may still reference it.

### 15.4 Tenant isolation

A background worker does not automatically inherit the original HTTP request's thread-local tenant context.

Capture the tenant identifier at dispatch time, validate it at execution time, establish the tenant context for the duration of the job, and always clear that context afterward.

### 15.5 Sensitive data

Do not persist passwords, access tokens, API secrets, or unnecessary personal data in job payloads. Persist stable identifiers and retrieve protected data through the appropriate service.

### 15.6 Observability

Log at least:

- Job ID.
- Job type.
- Attempt number.
- Correlation ID.
- Tenant ID where appropriate.
- Start and completion times.
- Failure details without exposing secrets.

The shared middleware correlation ID can be propagated into `JobOptions` when dispatching from an HTTP request.

---

## 16. Testing strategy

Test the queue in layers.

### Contract tests

- Reject null jobs.
- Reject null options.
- Reject negative delay.
- Reject jobs without registered handlers.
- Reject duplicate handlers for the same job type.
- Verify serialization and deserialization.

### Provider integration tests

- Verify immediate jobs are persisted.
- Verify delayed jobs are scheduled.
- Verify workers invoke the correct handler.
- Verify handler exceptions are visible to JobRunr.
- Verify retry behavior.
- Verify job records survive an application restart.

### Business handler tests

Test the business handler independently of JobRunr by invoking it with a job payload and `JobExecutionContext`.

### Build commands

```powershell
.\mvnw.cmd clean compile
.\mvnw.cmd test
```

Use a test database or isolated schema for integration tests. Avoid running destructive queue tests against production data.

---

## 17. Current implementation status

| Capability | Status |
|---|---|
| `PlatformJob` | Implemented in Phase 2 |
| `PlatformJobHandler` | Implemented in Phase 2 |
| `JobExecutionContext` | Implemented in Phase 2 |
| `JobOptions` | Implemented in Phase 3 |
| `JobDispatcher` | Implemented in Phase 3 |
| Handler registry | Supplied in Phase 4 |
| Job executor | Supplied in Phase 4 |
| JobRunr dispatcher | Supplied in Phase 4 |
| MySQL-backed JobRunr storage | Configured in Phase 1; runtime verification pending |
| Real business job execution | Pending integration test |
| Transactional outbox | Not implemented |
| Job status facade | Not implemented |
| Secure dashboard | Not implemented |

Do not mark the integration complete until Maven compilation and an end-to-end test confirm that a job is persisted, claimed by a worker, and executed by the correct handler.

---

## 18. Recommended next phases

1. **Compile and correct the provider integration** against the exact JobRunr and Jackson versions in the project.
2. **End-to-end test** using a simple business job and verify its persistence and execution.
3. **Add a queue status API** to inspect job state without exposing JobRunr types to business modules.
4. **Add tenant-context propagation and observability.**
5. **Add transactional outbox support** for critical workflows.
6. **Add integration and failure-recovery tests.**
7. **Secure monitoring and operational controls.**

The goal is to keep business modules dependent on `JobDispatcher` and the shared job contracts, while all provider-specific scheduling and persistence remain inside `infrastructureShared/queue/provider`.
