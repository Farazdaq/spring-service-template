# Service Communication Infrastructure

## Implementation, Architecture, Usage, and Adding Future Transports

**Project:** Spring Service Template\
**Module:** `infrastructureShared/serviceCommunication`\
**Architecture:** Service-Oriented Architecture (SOA)\
**Framework:** Spring Boot 4.1.2\
**Language:** Java 17

------------------------------------------------------------------------

## 1. Purpose

The `serviceCommunication` module provides reusable infrastructure for
communication between application services. It centralizes message
contracts, envelopes, transport selection, local event dispatch, HTTP
request-response communication, and Kafka event publishing and
consumption.

Business services should depend on communication contracts rather than
directly depending on transport APIs.

For example, the Orders service publishes an `OrderCreatedEvent` through
`MessagePublisher`. It does not need to construct a Kafka producer
itself. The communication infrastructure selects the configured
transport and performs the transport-specific work.

The module is infrastructure, not a business service. It must not own
order, payment, identity, notification, or other domain rules.

### What this module is intended to solve

-   Avoid duplicating producer and consumer implementations in every
    service.
-   Keep business services independent of Kafka, HTTP, and other
    transport APIs.
-   Standardize message envelopes, metadata, headers, and message
    results.
-   Centralize transport registration and selection.
-   Provide reusable synchronous and asynchronous communication
    patterns.
-   Provide a consistent place for transport-level error handling and
    future reliability capabilities.

------------------------------------------------------------------------

## 2. Architectural position

``` text
Spring Boot SOA Application
|
+-- infrastructureShared/
|   +-- serviceCommunication/
|       +-- config/
|       +-- contract/
|       +-- model/
|       +-- event/
|       +-- application/
|       +-- transport/
|           +-- contract/
|           +-- registry/
|           +-- routing/
|           +-- local/
|           +-- http/
|           +-- kafka/
|           +-- rabbitmq/       (future)
|           +-- grpc/           (future)
|           +-- webhook/        (future)
|
+-- services/
    +-- identity/
    +-- orders/
    +-- payments/
    +-- notification/
    +-- mail/
    +-- products/
```

`infrastructureShared` provides technical capabilities. The business
services own their use cases, domain models, and business rules.

The current application is an SOA within one Spring Boot project. A
service module can initially run in the same process as other modules.
If a service is later deployed independently, it can communicate over a
network transport such as REST or Kafka.

A local in-process event is not a substitute for cross-process
communication.

------------------------------------------------------------------------

## 3. Communication styles

### 3.1 Synchronous request-response

The caller sends a request and waits for a response.

``` text
Orders Service
    |
    | RequestClient.send(...)
    v
Identity Service HTTP server
    |
    v
Identity application service
    |
    | Response
    v
Orders Service
```

Use synchronous communication when the caller needs the result before it
can continue, for example:

-   Retrieve customer information.
-   Validate an account.
-   Check an authorization decision.
-   Request a calculation or payment authorization.

The implemented request transport is HTTP REST. gRPC is a future
transport.

Avoid long chains of synchronous service calls. Each network dependency
adds latency and another possible failure point.

### 3.2 Asynchronous messaging

A producer publishes a message and does not wait for each consumer to
finish its business processing.

``` text
Orders Service
    |
    | OrderCreatedEvent
    v
Kafka topic
    |
    +--> Notification Service
    |
    +--> Analytics Service
    |
    +--> Other subscribers
```

Use asynchronous communication when other services can react
independently, for example:

-   Send an email or notification.
-   Update analytics.
-   Create an audit record.
-   Start a background workflow.
-   Inform other services that a business fact occurred.

Local event dispatch and Kafka are implemented. RabbitMQ and Webhooks
are planned transports.

------------------------------------------------------------------------

## 4. Module structure and responsibilities

The current intended structure is:

``` text
serviceCommunication/
|
+-- config/
|   +-- ServiceCommunicationConfiguration.java
|   +-- ServiceCommunicationProperties.java
|
+-- contract/
|   +-- MessagePublisher.java
|   +-- MessageConsumer.java
|   +-- RequestClient.java
|   +-- MessageHandler.java
|
+-- model/
|   +-- PlatformMessage.java
|   +-- MessageTransportType.java
|   +-- MessageEnvelope.java
|   +-- MessageMetadata.java
|   +-- MessageHeaders.java
|   +-- MessageResult.java
|
+-- event/
|   +-- DomainEvent.java
|   +-- IntegrationEvent.java
|   +-- EventRegistry.java
|   +-- LocalEventPublisher.java
|   +-- LocalEventHandler.java
|   +-- IntegrationEventPublisher.java
|   +-- IntegrationEventHandler.java
|
+-- application/
|   +-- DefaultLocalEventPublisher.java
|   +-- DefaultMessagePublisher.java
|   +-- DefaultMessageDispatcher.java
|
+-- transport/
    +-- contract/
    |   +-- TransportMessagePublisher.java
    |   +-- TransportMessageConsumer.java
    |
    +-- registry/
    |   +-- MessageTransportRegistry.java
    |
    +-- routing/
    |   +-- DefaultTransportMessagePublisher.java
    |   +-- DefaultTransportMessageConsumer.java
    |
    +-- local/
    |   +-- LocalMessageBroker.java
    |   +-- LocalTransportMessagePublisher.java
    |   +-- LocalTransportMessageConsumer.java
    |
    +-- http/
    |   +-- client/
    |   +-- server/
    |
    +-- kafka/
        +-- config/
        +-- serializer/
        +-- producer/
        +-- consumer/
        +-- error/
```

The RabbitMQ, gRPC, and Webhook folders are future extension points. A
folder or enum value alone does not mean that a transport is implemented
or production-ready.

------------------------------------------------------------------------

## 5. Shared contracts

These interfaces are the stable boundary between business services and
communication infrastructure.

### 5.1 `MessagePublisher`

Location: `contract/MessagePublisher.java`

``` java
<T extends PlatformMessage> MessageResult publish(
    String destination,
    MessageEnvelope<T> message
);
```

Publishes an integration message to a logical destination.

Example:

``` java
MessageResult result =
    messagePublisher.publish("orders.events", envelope);
```

The caller does not create a Kafka producer or HTTP request.

### 5.2 `MessageConsumer`

Location: `contract/MessageConsumer.java`

``` java
<T extends PlatformMessage> void subscribe(
    String destination,
    String messageType,
    Class<T> messageClass,
    MessageHandler<T> handler
);
```

Registers a handler for a message type on a destination.

### 5.3 `MessageHandler`

Location: `contract/MessageHandler.java`

``` java
void handle(MessageEnvelope<T> message);
```

Represents the application-side processing function for a received
message.

### 5.4 `RequestClient`

Location: `contract/RequestClient.java`

``` java
<TRequest, TResponse> TResponse send(
    String service,
    String operation,
    TRequest request,
    Class<TResponse> responseType
);
```

Provides synchronous request-response communication. The current
implementation uses HTTP REST.

------------------------------------------------------------------------

## 6. Message models

### 6.1 `PlatformMessage`

Every integration payload implements:

``` java
public interface PlatformMessage {
    String messageType();
    int schemaVersion();
}
```

Example:

``` java
public record OrderCreatedEvent(
    String orderId,
    String customerId
) implements PlatformMessage {

    @Override
    public String messageType() {
        return "order.created";
    }

    @Override
    public int schemaVersion() {
        return 1;
    }
}
```

The message type is a stable logical identifier. The schema version
identifies the payload contract version.

### 6.2 `MessageMetadata`

Metadata currently carries:

-   `messageId`: unique identifier for this message.
-   `source`: publishing service.
-   `occurredAt`: time the event occurred.
-   `correlationId`: connects operations belonging to the same request
    or workflow.
-   `causationId`: identifies the message or command that caused this
    message.
-   `tenantId`: tenant context when applicable.

Use correlation and causation identifiers consistently. They are
valuable for logs, tracing, and support investigations.

### 6.3 `MessageHeaders`

An immutable string-to-string map for technical metadata that does not
belong in the business payload.

Do not put essential business facts only in headers.

### 6.4 `MessageEnvelope`

The envelope combines:

``` text
MessageEnvelope
+-- messageType
+-- schemaVersion
+-- metadata
+-- headers
+-- payload
```

This gives transports a common message representation.

### 6.5 `MessageResult`

The publisher returns a result containing the message ID, destination,
transport, status, completion time, and optional detail.

Statuses:

-   `ACCEPTED`
-   `REJECTED`

`ACCEPTED` is transport-specific. For Kafka, it means the broker
acknowledged the send. It does not mean every consumer completed its
business processing. For local transport, it means the local transport
accepted the dispatch according to its implementation.

A rejected result must be handled by the calling application or a
higher-level reliability mechanism. Do not silently ignore it.

------------------------------------------------------------------------

## 7. Domain events versus integration events

A domain event describes something that happened within a domain model.
An integration event is a published contract intended for other services
or systems.

Do not automatically publish internal domain objects or JPA entities as
integration events.

Prefer a stable integration DTO:

``` java
public record OrderCreatedEvent(
    String orderId,
    String customerId,
    BigDecimal totalAmount
) implements IntegrationEvent {

    @Override
    public String messageType() {
        return "order.created";
    }

    @Override
    public int schemaVersion() {
        return 1;
    }
}
```

Keep integration contracts independent of internal persistence
structures. Changes to a database entity should not unintentionally
break other services.

------------------------------------------------------------------------

## 8. Transport registry and routing

`MessageTransportRegistry` keeps track of available transport publisher
and consumer implementations.

The transport contracts expose their type:

``` java
MessageTransportType transportType();
```

The registry can locate a publisher or consumer for a requested
transport type. The routing implementations use the registry to delegate
to the selected adapter.

Conceptually:

``` text
MessagePublisher
      |
      v
Transport routing
      |
      v
MessageTransportRegistry
      |
      +--> LOCAL
      +--> KAFKA
      +--> RABBITMQ (future)
      +--> REST
      +--> GRPC (future)
      +--> WEBHOOK (future)
```

Configured transport values:

``` properties
platform.communication.event-transport=LOCAL
platform.communication.request-transport=REST
```

For example:

``` properties
platform.communication.event-transport=KAFKA
platform.communication.request-transport=REST
```

This selects Kafka for integration events and REST for synchronous
requests, provided the required adapters are enabled and registered.

Do not assume that every enum value has a working adapter. Verify that
the corresponding publisher and consumer are registered.

------------------------------------------------------------------------

## 9. Local transport

Local transport dispatches messages inside the same application process.

``` text
Orders module
    |
    v
LocalMessageBroker
    |
    v
Notification module
```

Use local transport when modules share the same process and the event
does not need to survive an application restart.

Advantages:

-   No broker infrastructure.
-   Low latency.
-   Simple in-process dispatch.

Limitations:

-   Not durable.
-   Not cross-process.
-   No broker-managed replay.
-   A process crash can interrupt in-memory work.

Use Kafka or another broker when the receiving service is independently
deployed or durable asynchronous delivery is required.

------------------------------------------------------------------------

## 10. HTTP REST transport

The HTTP implementation has client and server responsibilities.

### 10.1 Client

The client resolves the configured service endpoint, builds the HTTP
request, sends it, and converts the response into the requested response
type.

Example endpoint configuration:

``` properties
platform.communication.services.identity=http://localhost:8081
platform.communication.services.notification=http://localhost:8082
platform.communication.services.mail=http://localhost:8083
```

Example application-side usage:

``` java
CustomerResponse customer = requestClient.send(
    "identity",
    "/internal/customers/" + customerId,
    request,
    CustomerResponse.class
);
```

The application service depends on `RequestClient`, not directly on
`RestClient`.

### 10.2 Server

The server side receives internal service requests and delegates to the
receiving service's application layer.

``` text
HTTP request
    |
    v
Identity HTTP server adapter
    |
    v
Identity application service
    |
    v
Identity domain
```

The HTTP server adapter should not contain business rules. Validate and
translate the transport request, then delegate to the service's
application use case.

### 10.3 When to use REST

Use REST when the caller needs a response immediately. Do not use it
merely because it is familiar. For notifications, audit events,
analytics, and other independent reactions, asynchronous messaging is
often a better fit.

------------------------------------------------------------------------

## 11. Kafka transport

Kafka provides asynchronous, broker-backed communication.

The implementation is organized into:

``` text
kafka/
+-- config/
+-- serializer/
+-- producer/
+-- consumer/
+-- error/
```

### 11.1 Configuration

The current configuration includes broker address, key/value serializers
and deserializers, consumer group ID, auto-commit behavior, and listener
acknowledgement mode.

Example:

``` properties
spring.kafka.bootstrap-servers=localhost:9092

spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer
spring.kafka.producer.value-serializer=org.apache.kafka.common.serialization.ByteArraySerializer

spring.kafka.consumer.group-id=${platform.communication.service-name:spring-service-template}
spring.kafka.consumer.enable-auto-commit=false
spring.kafka.consumer.auto-offset-reset=earliest
spring.kafka.consumer.key-deserializer=org.apache.kafka.common.serialization.StringDeserializer
spring.kafka.consumer.value-deserializer=org.apache.kafka.common.serialization.ByteArrayDeserializer
```

### 11.2 Serializer and deserializer

The serializer converts `MessageEnvelope` into bytes.

The deserializer reconstructs the envelope and converts the payload to
the class registered by the consumer.

The consumer reads the message type before choosing the payload class.
It does not use an arbitrary Java class name supplied by the Kafka
message to load classes.

### 11.3 Producer

The producer:

1.  Resolves the logical destination to a Kafka topic.
2.  Serializes the envelope.
3.  Sends the record using the message ID as its current Kafka key.
4.  Waits for the broker acknowledgement up to the configured timeout.
5.  Returns an accepted or rejected `MessageResult`.

Example:

``` properties
platform.communication.kafka.enabled=true
platform.communication.kafka.topic-prefix=
platform.communication.kafka.send-timeout=10s
```

A destination such as `orders.events` maps to that topic when no prefix
is configured.

The message ID key is useful for identifying a message and keeping
retries of that same record associated with the same partition. It does
not group all events for the same order into one partition. If aggregate
ordering is required, add an explicit aggregate key to the publishing
contract and use the aggregate ID as the Kafka record key.

### 11.4 Consumer and subscription registry

The Kafka consumer uses a subscription registry keyed by topic and
message type.

One topic can carry multiple message types:

``` text
orders.events
    |
    +--> order.created
    |       |
    |       +--> OrderCreatedHandler
    |
    +--> order.cancelled
            |
            +--> OrderCancelledHandler
```

The implementation creates one listener container per topic and
dispatches each record to the matching registered subscription.

This avoids creating competing consumer containers for each message type
on the same topic, which could otherwise cause one handler to receive a
record intended for another handler and discard it.

### 11.5 Error handling

The Kafka error configuration provides an exponential retry backoff and
a dead-letter publishing recoverer.

The intended processing flow is:

``` text
Record received
      |
      v
Handler executes
      |
      +---- success ----> Record can be acknowledged
      |
      +---- failure ----> Retry according to backoff
                              |
                              +---- succeeds --> Record can be acknowledged
                              |
                              +---- exhausted --> Publish to DLT
```

The configured dead-letter suffix is `.DLT`, so `orders.events` maps to
`orders.events.DLT`.

Configuration example:

``` properties
platform.communication.kafka.error.enabled=true
platform.communication.kafka.error.max-attempts=3
platform.communication.kafka.error.initial-interval=1s
platform.communication.kafka.error.multiplier=2.0
platform.communication.kafka.error.max-interval=10s
platform.communication.kafka.error.dead-letter-enabled=true
platform.communication.kafka.error.dead-letter-suffix=.DLT
```

The retry policy and DLT flow must be tested against a running broker.
In particular, verify that DLT publication succeeds before the original
record is treated as recovered. Also verify that the DLT topic exists or
that the broker's topic-creation policy supports it.

A DLT is not a substitute for operational monitoring. Failed records
need inspection, alerting, and a controlled replay process.

------------------------------------------------------------------------

## 12. How application services use the infrastructure

The following examples show the intended usage pattern. Adapt package
names and constructor dependencies to the actual service classes in the
project.

### 12.1 Define an integration event

For example, in the Orders service:

``` java
public record OrderCreatedEvent(
    String orderId,
    String customerId,
    BigDecimal totalAmount
) implements IntegrationEvent {

    @Override
    public String messageType() {
        return "order.created";
    }

    @Override
    public int schemaVersion() {
        return 1;
    }
}
```

The event belongs to the service's integration contract area, not to the
Kafka producer package.

### 12.2 Publish an event from Orders

``` java
@Service
public class OrderEventPublisher {

    private final IntegrationEventPublisher eventPublisher;

    public OrderEventPublisher(
        IntegrationEventPublisher eventPublisher
    ) {
        this.eventPublisher = eventPublisher;
    }

    public void publishOrderCreated(OrderCreatedEvent event) {
        eventPublisher.publish(event);
    }
}
```

This example assumes the implemented `IntegrationEventPublisher` API
exposes the shown `publish` operation. If the project's exact method
signature differs, use the actual contract in the source.

If publishing directly through `MessagePublisher`, create the envelope
using the existing envelope factory and call
`publish(destination, envelope)`.

### 12.3 Consume an event in Notification

``` java
@Service
public class OrderCreatedNotificationListener {

    private final MessageConsumer messageConsumer;
    private final NotificationApplicationService notificationService;

    public OrderCreatedNotificationListener(
        MessageConsumer messageConsumer,
        NotificationApplicationService notificationService
    ) {
        this.messageConsumer = messageConsumer;
        this.notificationService = notificationService;
    }

    @PostConstruct
    public void subscribe() {
        messageConsumer.subscribe(
            "orders.events",
            "order.created",
            OrderCreatedEvent.class,
            this::handle
        );
    }

    private void handle(
        MessageEnvelope<OrderCreatedEvent> envelope
    ) {
        notificationService.notifyOrderCreated(
            envelope.payload()
        );
    }
}
```

The listener is an adapter. The actual notification business logic
belongs in `NotificationApplicationService`.

Register subscriptions once during application startup. Avoid
registering them each time a request is handled.

### 12.4 Synchronous service request

An Orders application service can use `RequestClient` to request
customer information from Identity:

``` java
CustomerResponse customer = requestClient.send(
    "identity",
    "/internal/customers/" + customerId,
    request,
    CustomerResponse.class
);
```

The exact request and response DTOs should be defined as stable service
API contracts.

Do not expose JPA entities as cross-service response objects.

------------------------------------------------------------------------

## 13. Example: how services communicate in a real workflow

Consider a customer placing an order.

``` text
                    Customer
                       |
                       v
                 Orders Service
                       |
             1. Validate customer
                       |
                       v
                 Identity Service
                       |
             2. Customer response
                       |
                       v
                 Orders Service
                       |
                 3. Save order
                       |
                       v
               OrderCreatedEvent
                       |
                       v
                     Kafka
                /      |       \
               /       |        \
              v        v         v
        Notification  Analytics  Other service
           Service     Service
              |
              v
          Mail Service
              |
              v
          Email provider
```

The interaction uses different communication styles for different
requirements:

1.  REST is used when Orders needs an immediate customer validation
    response.
2.  Orders persists the order.
3.  Orders publishes an integration event.
4.  Kafka distributes the event.
5.  Notification and Analytics independently process it.
6.  Notification may use another synchronous or asynchronous integration
    to deliver the notification.

The services remain independent because they communicate through
contracts and supported transports.

Important: publishing an event after a database commit can still lose
the event if the application crashes between the commit and publication.
The transactional Outbox pattern is the planned solution for this
reliability gap.

------------------------------------------------------------------------

## 14. Choosing the right transport

  Requirement                                    Suitable transport
  ---------------------------------------------- --------------------
  Communication inside one application process   Local
  Durable asynchronous event distribution        Kafka
  Flexible routing and work queues               RabbitMQ
  Immediate request-response                     REST
  Typed high-performance RPC or streaming        gRPC
  Deliver events to an external HTTP endpoint    Webhook

Do not force every service interaction through Kafka.

Choose the transport based on delivery guarantees, latency, coupling,
routing needs, and operational requirements.

------------------------------------------------------------------------

## 15. How to implement a new transport in the future

This is the extension procedure for adding RabbitMQ, gRPC, Webhooks, or
another transport without rewriting business services.

The key principle is:

**Implement the existing transport contracts. Do not change business
services to use the new transport's native API.**

### Step 1: Confirm the communication pattern

Decide whether the new transport is for:

-   Message publishing.
-   Message consumption.
-   Request-response.
-   External event delivery.

Not every transport needs to implement every contract.

For example:

-   RabbitMQ normally needs publisher and consumer adapters.
-   gRPC normally needs a request client and server adapter; it may also
    support streaming.
-   Webhooks normally need an outbound delivery adapter and possibly an
    inbound HTTP receiver.

Do not implement an artificial consumer or publisher if the transport
does not support that use case.

### Step 2: Add the transport type

Update `MessageTransportType` only if the new type does not already
exist.

For example, RabbitMQ is already represented by:

``` java
RABBITMQ
```

Do not add duplicate enum values.

### Step 3: Create the transport package

Example for RabbitMQ:

``` text
transport/
+-- rabbitmq/
    +-- config/
    +-- serializer/
    +-- producer/
    +-- consumer/
    +-- error/
```

Example for gRPC:

``` text
transport/
+-- grpc/
    +-- config/
    +-- client/
    +-- server/
    +-- interceptor/
    +-- exception/
```

Keep transport-specific code inside its own package.

### Step 4: Add transport dependencies

Add the required dependency to `pom.xml`.

Use a Spring Boot-managed dependency version where available. Avoid
independently pinning a version that conflicts with the Spring Boot
dependency management.

Compile immediately after adding the dependency.

### Step 5: Add transport properties

Create a properties class under the transport's `config` package.

For example:

``` java
@ConfigurationProperties(prefix = "platform.communication.rabbitmq")
public class RabbitMqTransportProperties {

    private boolean enabled = false;

    // Add transport-specific settings.
}
```

Use properties for configurable infrastructure behavior.

Do not hardcode broker addresses, credentials, queue names, or timeouts
in business services.

Credentials should come from secure configuration or a secrets manager,
not committed source code.

### Step 6: Implement the transport publisher

For a message transport, implement:

``` java
public class RabbitMqTransportMessagePublisher
        implements TransportMessagePublisher {

    @Override
    public MessageTransportType transportType() {
        return MessageTransportType.RABBITMQ;
    }

    // Implement the existing publish contract.
}
```

The implementation should:

1.  Validate the destination.
2.  Convert the envelope into the transport representation.
3.  Send the message.
4.  Apply the transport's acknowledgement semantics.
5.  Return an accurate `MessageResult` or propagate a clearly defined
    failure.

Do not claim that a message is accepted before the transport has
provided the acknowledgement required by the contract.

### Step 7: Implement the transport consumer

If the transport supports message consumption, implement:

``` java
public class RabbitMqTransportMessageConsumer
        implements TransportMessageConsumer {

    @Override
    public MessageTransportType transportType() {
        return MessageTransportType.RABBITMQ;
    }

    // Implement the existing subscribe contract.
}
```

The consumer should:

1.  Register subscriptions.
2.  Receive records or messages.
3.  Identify the logical message type.
4.  Deserialize using the registered payload class.
5.  Dispatch to `MessageHandler`.
6.  Apply acknowledgement and failure behavior appropriate to the
    transport.

Do not copy Kafka-specific listener-container code into RabbitMQ. Each
adapter should use its own transport's native lifecycle and
acknowledgement model.

### Step 8: Register the implementation

Ensure the new publisher and consumer are Spring beans, conditionally
enabled where appropriate.

For example:

``` java
@Component
@ConditionalOnProperty(
    prefix = "platform.communication.rabbitmq",
    name = "enabled",
    havingValue = "true"
)
public class RabbitMqTransportMessagePublisher
        implements TransportMessagePublisher {
    // Implementation
}
```

The registry should discover the implementation through the existing
dependency-injection setup.

Verify that duplicate transport registrations are rejected and that the
registry can resolve the new transport.

### Step 9: Add transport configuration

Example:

``` properties
platform.communication.rabbitmq.enabled=true
```

Then select the transport through the existing communication
configuration, if it is appropriate as the default:

``` properties
platform.communication.event-transport=RABBITMQ
```

Do not enable a transport until its required beans, broker
configuration, and infrastructure are available.

### Step 10: Add transport-specific error handling

Every transport has different failure semantics.

Examples:

-   Kafka: retry, offset management, dead-letter topics.
-   RabbitMQ: acknowledgement, requeue, dead-letter exchanges.
-   REST: HTTP status handling, timeouts, retry policy.
-   gRPC: status codes, deadlines, cancellation.
-   Webhooks: endpoint delivery attempts, signing, backoff, delivery
    records.

Reuse shared reliability policies where appropriate, but do not hide
important transport-specific behavior behind an overly generic
abstraction.

### Step 11: Add tests

At minimum, add:

-   Publisher success test.
-   Publisher failure test.
-   Consumer subscription test.
-   Correct message-type dispatch test.
-   Unknown message-type test.
-   Serialization/deserialization test.
-   Registry selection test.
-   Configuration enable/disable test.
-   Broker integration test using a real or containerized broker where
    appropriate.
-   Retry and acknowledgement tests.

A successful compile is not proof that the transport works against a
real broker or remote service.

### Step 12: Verify that business services remain unchanged

This is the most important architectural test.

A business service should continue to depend on:

``` java
MessagePublisher
MessageConsumer
RequestClient
```

It should not need to import:

``` java
KafkaTemplate
RabbitTemplate
KafkaListener
GrpcChannel
WebClient
```

Those APIs belong in transport adapters.

If adding a transport forces multiple business services to change their
implementation, review the abstraction and service boundaries.

------------------------------------------------------------------------

## 16. Production considerations and remaining work

The current implementation provides a foundation, but the following
capabilities need additional implementation and verification before
production use.

### 16.1 Transactional Outbox

Problem:

A service commits a database transaction, then crashes before publishing
the integration event.

The database change succeeds, but the event is lost.

Solution:

Persist the business change and an outbox record in the same database
transaction. A publisher later reads pending outbox records and sends
them to the transport.

### 16.2 Inbox and idempotency

A broker may redeliver a message.

A consumer must avoid applying the same business operation twice.

Use a durable inbox or processed-message store keyed by message ID, with
an appropriate transaction boundary.

### 16.3 Retry and dead-letter operations

Retries should distinguish transient failures from permanent failures.

Add:

-   Bounded retry policies.
-   Dead-letter monitoring.
-   Controlled replay.
-   Alerts for repeated failures.
-   Retention and cleanup policies.

### 16.4 Ordering and partitioning

If events for one aggregate must be processed in order, use a stable
aggregate key as the Kafka record key.

The current message-ID key does not guarantee ordering for all events
belonging to the same order or customer.

### 16.5 Schema evolution

Integration event contracts are long-lived interfaces between services.

Use:

-   Explicit schema versions.
-   Backward-compatible changes where possible.
-   Contract tests.
-   A documented migration policy.
-   A schema registry if the system's scale and governance requirements
    justify it.

### 16.6 Observability

Carry correlation IDs across service boundaries.

Record useful fields such as:

-   Message ID.
-   Message type.
-   Source service.
-   Destination.
-   Transport.
-   Correlation ID.
-   Processing duration.
-   Failure reason.

Avoid logging secrets, credentials, or sensitive payload data.

### 16.7 Security

Production service communication should include:

-   Service authentication.
-   Authorization for internal operations.
-   TLS.
-   Broker authentication and ACLs.
-   Webhook signature validation.
-   Secret management.
-   Tenant boundary enforcement where applicable.

### 16.8 Runtime and integration testing

The current successful Maven compilation confirms that the Java sources
compile. It does not establish that Kafka broker delivery, retries, DLT
publishing, or independent service communication have been verified at
runtime.

Those behaviors require integration tests against the actual transport
infrastructure.

------------------------------------------------------------------------

## 17. Implementation status

  -----------------------------------------------------------------------
  Capability                          Status
  ----------------------------------- -----------------------------------
  Shared message contracts            Implemented

  Message envelope and metadata       Implemented

  Local event transport               Implemented

  Integration event foundation        Implemented

  Transport registry and routing      Implemented

  HTTP REST client                    Implemented

  HTTP REST server                    Implemented in the project; verify
                                      its endpoints and runtime behavior

  Kafka configuration                 Implemented

  Kafka serialization                 Implemented

  Kafka producer                      Implemented

  Kafka consumer and subscription     Implemented
  registry                            

  Kafka retry and DLT configuration   Implemented; compile/runtime
                                      verification required

  Kafka broker integration tests      Pending

  Transactional Outbox and Inbox      Planned

  RabbitMQ                            Planned

  gRPC                                Planned

  Webhooks                            Planned

  Full production observability and   Pending
  reliability                         
  -----------------------------------------------------------------------

------------------------------------------------------------------------

## 18. Architectural rules

Keep these rules when extending the project:

1.  Business services depend on shared communication contracts.
2.  Transport-specific APIs remain inside transport adapters.
3.  Domain events and integration events are separate concepts.
4.  Integration event payloads are stable contracts, not persistence
    entities.
5.  Local events are not durable distributed messaging.
6.  Use REST or gRPC when an immediate response is required.
7.  Use Kafka or RabbitMQ when asynchronous delivery is appropriate.
8.  Do not assume that broker acceptance means business processing
    succeeded.
9.  Design consumers to handle duplicate delivery.
10. Use Outbox/Inbox patterns when reliable database-to-message delivery
    is required.
11. Keep correlation and causation identifiers across communication
    boundaries.
12. Add tests for every new transport.
13. Do not enable a transport until its runtime configuration is
    complete.
14. Preserve business-service independence when adding new transports.

------------------------------------------------------------------------

## 19. Final architecture summary

The `serviceCommunication` module is the communication boundary shared
by the SOA services.

``` text
                  BUSINESS SERVICES
                         |
          +--------------+--------------+
          |              |              |
       Orders         Identity       Notification
          |              |              |
          +--------------+--------------+
                         |
                         v
              SHARED COMMUNICATION
                         |
          +--------------+--------------+
          |              |              |
       Contracts      Models        Routing
          |              |              |
          +--------------+--------------+
                         |
                         v
                   TRANSPORTS
                         |
          +--------------+--------------+
          |              |              |
        Local           REST           Kafka
                                       |
                                  Future:
                                  RabbitMQ
                                  gRPC
                                  Webhooks
```

The objective is not to make every service communicate in the same way.
The objective is to give every service a consistent communication
boundary while allowing each interaction to use the transport best
suited to its requirements.

**The result:** business services own business capabilities;
`serviceCommunication` owns reusable communication infrastructure;
transport adapters own the technical details of delivering messages and
requests.
