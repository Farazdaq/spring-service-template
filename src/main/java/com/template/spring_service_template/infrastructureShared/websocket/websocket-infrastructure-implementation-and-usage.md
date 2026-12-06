# Shared WebSocket Infrastructure — Implementation, Architecture, and Usage Guide

**Project:** `spring-service-template`  
**Package:** `com.template.spring_service_template.infrastructureShared.websocket`  
**Platform:** Spring Boot 4.1.2, Java 17, Spring WebSocket, STOMP, Spring Security JWT

---

## 1. Purpose of this module

The `infrastructureShared/websocket` module provides reusable real-time communication infrastructure for the application.

It handles the technical work that every real-time feature would otherwise have to implement independently:

- WebSocket/STOMP endpoint registration
- Message broker configuration
- Heartbeats and transport limits
- JWT authentication during the STOMP connection
- Destination-level authorization for client SEND and SUBSCRIBE operations
- Connected-session tracking
- A shared API for application services to push messages to users, topics, and rooms

It does **not** implement business features such as chat rules, notification preferences, order ownership, room membership, or dashboard calculations. Those remain in the relevant application/domain services.

### The responsibility boundary

```text
                         CLIENT APPLICATIONS
                  Web / Mobile / Desktop clients
                              |
                         STOMP over WS
                              |
                              v
+----------------------------------------------------------------+
|                    infrastructureShared/websocket              |
|                                                                |
|  Endpoint + Broker + Heartbeats + JWT + Destination Policy     |
|  Session Registry + WebSocketMessagePublisher                  |
+----------------------------------------------------------------+
             |                         ^
             | inbound commands        | outbound real-time events
             v                         |
+----------------------------------------------------------------+
|                       BUSINESS SERVICES                        |
|                                                                |
|  Chat Service       Notification Service       Order Service   |
|  - room membership  - notification rules       - order access  |
|  - message rules    - preferences               - status rules |
|  - persistence      - persistence                - persistence |
+----------------------------------------------------------------+
```

**Why this separation matters:** the Chat service should not need to know how JWT is decoded, how STOMP heartbeats work, or how the broker is configured. It should ask the shared publisher to deliver a message. Conversely, the shared WebSocket module should not decide whether a user is allowed to join a particular chat room or view a particular order.

---

## 2. WebSocket versus service-to-service communication

This project also has `infrastructureShared/serviceCommunication`. The two modules solve different problems.

| Capability | WebSocket infrastructure | Service communication |
|---|---|---|
| Main direction | Server/client real-time channel | Backend service to backend service |
| Typical use | Chat, live notifications, dashboards, live status | REST calls, Kafka events, RabbitMQ, gRPC |
| Connection | Long-lived client connection | Request or transport-specific connection |
| Client subscription | Yes, through STOMP destinations | No |
| Example | Push `order.status.changed` to a browser | Orders service publishes `OrderStatusChanged` integration event |

A business service can use both. For example, the Orders service may publish a durable integration event through service communication, while the Notification service consumes it and pushes a user-facing WebSocket notification.

WebSocket is not a replacement for Kafka, RabbitMQ, REST, or gRPC.

---

## 3. Module structure and the responsibility of each file

```text
infrastructureShared/
└── websocket/
    ├── config/
    │   ├── WebSocketProperties.java
    │   ├── WebSocketConfiguration.java
    │   └── WebSocketEndpointConfiguration.java
    │
    ├── contract/
    │   ├── WebSocketMessagePublisher.java
    │   ├── WebSocketSessionRegistry.java
    │   └── WebSocketAuthorizationPolicy.java
    │
    ├── model/
    │   ├── WebSocketMessage.java
    │   ├── WebSocketMessageType.java
    │   └── WebSocketSessionInfo.java
    │
    ├── connection/
    │   ├── DefaultWebSocketSessionRegistry.java
    │   └── WebSocketLifecycleListener.java
    │
    ├── messaging/
    │   └── DefaultWebSocketMessagePublisher.java
    │
    └── security/
        ├── WebSocketJwtChannelInterceptor.java
        ├── WebSocketAuthorizationInterceptor.java
        ├── DefaultWebSocketAuthorizationPolicy.java
        └── WebSocketAuthenticationException.java
```

### 3.1 `config/WebSocketProperties.java`

Binds settings under `platform.websocket`.

It centralizes values that may differ between local, staging, and production environments:

- Whether the feature is enabled
- WebSocket endpoint path
- Allowed browser origins
- STOMP application destination prefix
- STOMP user destination prefix
- Broker destination prefixes
- Incoming/outgoing heartbeat durations
- Message size, send buffer, and send-time limits

This avoids scattering infrastructure settings through Java configuration.

### 3.2 `config/WebSocketConfiguration.java`

Enables Spring's STOMP message broker support and configures:

- `/app` as the application destination prefix
- `/user` as the user destination prefix
- `/topic` and `/queue` as simple-broker destination prefixes
- Heartbeats using a dedicated `TaskScheduler`
- Inbound channel interceptors, in this order:
  1. `WebSocketJwtChannelInterceptor`
  2. `WebSocketAuthorizationInterceptor`
- WebSocket transport limits
- Preserve-publish-order behavior

The simple broker is an in-process broker. It is useful for development and a single application instance; it is not a distributed broker for multi-instance production deployments.

### 3.3 `config/WebSocketEndpointConfiguration.java`

Registers the STOMP endpoint, normally `/ws`, and applies the configured allowed-origin patterns.

The endpoint is the network address to which browser/mobile clients connect. It is not the same thing as a STOMP destination such as `/topic/rooms/room-123`.

### 3.4 `contract/WebSocketMessagePublisher.java`

This is the main API that business services should inject.

```java
public interface WebSocketMessagePublisher {
    void sendToUser(String subject, String destination, WebSocketMessage<?> message);
    void sendToTopic(String destination, WebSocketMessage<?> message);
    void sendToRoom(String roomId, WebSocketMessage<?> message);
}
```

Business services depend on this contract rather than `SimpMessagingTemplate`. This keeps Spring broker details inside the infrastructure module and makes the business code easier to test.

### 3.5 `messaging/DefaultWebSocketMessagePublisher.java`

Implements the publisher using Spring's `SimpMessagingTemplate`.

Its destination mapping is:

| Method | Actual broker destination |
|---|---|
| `sendToUser(subject, "notifications", message)` | User destination `/queue/notifications` for that subject |
| `sendToTopic("system.announcements", message)` | `/topic/system.announcements` |
| `sendToRoom("room-123", message)` | `/topic/rooms/room-123` |

The publisher validates destination identifiers against `[A-Za-z0-9._-]+`. This prevents callers from injecting arbitrary path separators or destination fragments into the destination values accepted by these methods.

**Important:** `sendToUser` uses the subject as the Spring user destination key. The authenticated STOMP principal's name must resolve to the same subject value. Confirm this mapping in the existing `JwtAuthenticationConverter` and principal implementation.

### 3.6 `model/WebSocketMessage.java`

The shared message envelope is:

```java
public record WebSocketMessage<T>(
    UUID messageId,
    WebSocketMessageType type,
    String event,
    Instant occurredAt,
    T payload
) {}
```

The `create(...)` factory generates a UUID and timestamp. The payload is generic, so a Chat service can send a chat DTO and an Orders service can send an order-status DTO without creating separate infrastructure envelopes.

Example JSON shape:

```json
{
  "messageId": "c8f9c2d0-91a5-4a76-9d65-35e4f5d36c70",
  "type": "NOTIFICATION",
  "event": "order.status.changed",
  "occurredAt": "2026-12-06T10:15:30Z",
  "payload": {
    "orderId": "ORD-10025",
    "status": "SHIPPED"
  }
}
```

The UUID above is illustrative. Actual messages receive a newly generated ID.

`WebSocketMessageType` currently defines:

- `EVENT`
- `NOTIFICATION`
- `CHAT`
- `STATUS`
- `ERROR`

The `event` field is the application-level event name. Clients can use it to select the correct handler. Keep event names stable and version payloads deliberately when clients may be deployed independently.

### 3.7 `security/WebSocketJwtChannelInterceptor.java`

The browser WebSocket handshake is not where this module reads the JWT. The client sends the bearer token in the STOMP `CONNECT` frame's native `Authorization` header.

The interceptor:

1. Runs for inbound STOMP messages.
2. Detects `CONNECT`.
3. Reads `Authorization`.
4. Requires the `Bearer ` prefix and a non-empty token.
5. Decodes the token using the application's existing `JwtDecoder`.
6. Converts the decoded JWT using the existing `JwtAuthenticationConverter`.
7. Places the resulting `Authentication` on the STOMP session with `accessor.setUser(...)`.
8. Rejects the connection if decoding/conversion fails or the authentication is not authenticated.

This reuses the platform's JWT rules rather than creating a second JWT implementation for WebSocket.

JWT signature, issuer, audience, and timestamp validation depend on the configured `JwtDecoder`. Do not assume those checks exist unless the existing decoder is configured to perform them.

### 3.8 `security/WebSocketAuthorizationInterceptor.java`

Runs after the JWT interceptor for inbound STOMP traffic.

For `SEND` and `SUBSCRIBE`, it:

- Requires the STOMP session user to be an `Authentication`.
- Calls `WebSocketAuthorizationPolicy`.
- Rejects the message when the policy returns `false`.

This is destination-level authorization. It is not a substitute for business authorization.

### 3.9 `security/DefaultWebSocketAuthorizationPolicy.java`

The current default policy:

- Requires an authenticated principal.
- Allows client `SEND` only to `/app/**`.
- Allows client `SUBSCRIBE` only to `/topic/**`, `/queue/**`, `/user/queue/**`, or `/user/topic/**`.
- Rejects other destinations for these two commands.

This prevents a client from publishing directly to broker topics. It does **not** establish that the user belongs to a particular room or owns a particular order.

### 3.10 `connection/DefaultWebSocketSessionRegistry.java`

Stores active session metadata in a `ConcurrentHashMap`, keyed by WebSocket session ID.

It supports:

- Register a connected session
- Remove a disconnected session
- Find sessions for a subject
- List all locally known sessions
- Count active local sessions

`WebSocketSessionInfo` stores the session ID, subject, tenant ID, whether the principal is a user or client, and the connection time.

This registry is local to one application process. It is not a cluster-wide session directory.

### 3.11 `connection/WebSocketLifecycleListener.java`

Listens for Spring's connected and disconnected events.

On connection, it reads the authenticated session principal, extracts the `PlatformPrincipal` identity, and registers a `WebSocketSessionInfo`.

On disconnect, it removes the session ID from the registry.

The listener must read `PlatformPrincipal` from the Spring Security `Authentication` principal. The safe type-checking form is:

```java
if (accessor.getSessionId() == null
        || !(accessor.getUser() instanceof Authentication authentication)
        || !(authentication.getPrincipal() instanceof PlatformPrincipal principal)) {
    return;
}
```

Do not call `getPrincipal()` directly on `accessor.getUser()` when its declared type is `Principal`; `getPrincipal()` belongs to Spring Security's `Authentication` interface.

---

## 4. Add the dependency

In the project's `pom.xml`, add the Spring Boot-managed dependency. Do not add a separate version when the Spring Boot dependency management already manages it.

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-websocket</artifactId>
</dependency>
```

Keep the existing MVC and Spring Security dependencies. This module uses Spring WebSocket/STOMP alongside the application's HTTP API.

---

## 5. Configure the application

Add to `src/main/resources/application.properties`:

```properties
# Enable shared WebSocket infrastructure
platform.websocket.enabled=true

# Network endpoint
platform.websocket.endpoint=/ws

# Frontend origins allowed to open the WebSocket connection
platform.websocket.allowed-origin-patterns=http://localhost:3000,http://localhost:5173

# STOMP destination conventions
platform.websocket.application-destination-prefix=/app
platform.websocket.user-destination-prefix=/user
platform.websocket.broker-destination-prefixes=/topic,/queue

# STOMP broker heartbeats
platform.websocket.heartbeat-incoming=30s
platform.websocket.heartbeat-outgoing=30s

# Transport limits
platform.websocket.message-size-limit=65536
platform.websocket.send-buffer-size-limit=524288
platform.websocket.send-time-limit-millis=15000
```

### Environment-specific configuration

For production, replace local development origins with the exact trusted frontend origins. Do not use a wildcard origin policy for a credentialed application.

For example, a production configuration might use:

```properties
platform.websocket.allowed-origin-patterns=https://app.example.com,https://admin.example.com
```

The hostnames are examples; replace them with the real deployed frontend origins.

To disable the feature in a particular environment:

```properties
platform.websocket.enabled=false
```

The configuration classes are conditional on `platform.websocket.enabled=true` (or when the property is missing, because `matchIfMissing=true`).

---

## 6. Update HTTP security for the handshake

The HTTP security filter chain must allow the WebSocket handshake endpoint to reach the WebSocket infrastructure. In the existing `SecurityFilterChainConfiguration`, add the endpoint matcher **before** the catch-all authenticated rule:

```java
authorize.requestMatchers("/ws").permitAll();
```

For example, the relevant ordering should be conceptually:

```java
authorize
    .requestMatchers("/ws").permitAll()
    // Keep the project's existing public endpoint rules here.
    .anyRequest().authenticated();
```

Do not replace the rest of the project's security configuration with this abbreviated example.

If `platform.websocket.endpoint` changes from `/ws`, update this HTTP matcher to the same path.

### Why is the handshake permitted?

The browser's normal WebSocket handshake does not reliably provide the custom STOMP `Authorization` native header. In this implementation, JWT authentication happens in the STOMP `CONNECT` frame after the transport connection is opened.

Therefore:

- `/ws` is permitted at the HTTP handshake layer.
- STOMP `CONNECT` must contain a valid bearer token.
- Unauthenticated clients cannot pass the module's authenticated `SEND` and `SUBSCRIBE` checks.

`permitAll()` on `/ws` does **not** mean application messaging is anonymous.

---

## 7. How a client connects

The endpoint is `/ws`. STOMP destinations are used after the connection is established.

### 7.1 Install the JavaScript STOMP client

For a browser application using npm:

```bash
npm install @stomp/stompjs
```

This is a client-side dependency; it is not added to the Spring Boot Maven project.

### 7.2 Connect with a JWT

Example using `@stomp/stompjs`:

```javascript
import { Client } from "@stomp/stompjs";

const token = getAccessToken(); // Read from your application's auth mechanism.

const client = new Client({
  brokerURL: "ws://localhost:8080/ws",

  connectHeaders: {
    Authorization: `Bearer ${token}`,
  },

  reconnectDelay: 5000,
  heartbeatIncoming: 30000,
  heartbeatOutgoing: 30000,

  onConnect: () => {
    console.log("WebSocket/STOMP connected");

    client.subscribe("/user/queue/notifications", (frame) => {
      const message = JSON.parse(frame.body);
      console.log("Notification:", message);
    });
  },

  onStompError: (frame) => {
    console.error("STOMP error:", frame.headers["message"]);
    console.error(frame.body);
  },

  onWebSocketError: (error) => {
    console.error("WebSocket transport error:", error);
  },
});

client.activate();
```

For an HTTPS website, use `wss://your-api-host/ws` rather than `ws://`. Do not put the JWT in the URL query string. The token belongs in the STOMP `CONNECT` native header.

The token must be the same kind of access token accepted by the application's existing `JwtDecoder` and `JwtAuthenticationConverter`.

### 7.3 Subscribe to a room

```javascript
const roomSubscription = client.subscribe(
  "/topic/rooms/room-123",
  (frame) => {
    const message = JSON.parse(frame.body);
    console.log("Room message:", message);
  }
);
```

The current default policy permits this destination for authenticated clients. The Chat service must still verify room membership before sending room data and before accepting a chat command.

### 7.4 Send a command to the backend

```javascript
client.publish({
  destination: "/app/chat.send",
  body: JSON.stringify({
    roomId: "room-123",
    text: "Hello everyone",
  }),
});
```

`/app/chat.send` is routed to a Spring `@MessageMapping("chat.send")` handler in the business application. The shared infrastructure does not create that handler automatically.

### 7.5 Disconnect cleanly

```javascript
await client.deactivate();
```

Deactivate the client when the user logs out, the application shuts down, or the real-time feature is no longer needed. Also clear any application-level subscriptions or state associated with the connection.

### 7.6 Mobile and other clients

Any STOMP 1.2-compatible client can use the same protocol:

1. Open a WebSocket connection to `/ws`.
2. Send a STOMP `CONNECT` frame.
3. Include `Authorization: Bearer <access-token>` in the CONNECT native headers.
4. Wait for `CONNECTED`.
5. Subscribe to permitted destinations.
6. Publish commands to `/app/**`.
7. Disconnect when finished.

The exact client library differs by platform, but the server-side protocol and destination rules remain the same.

---

## 8. How business services use the shared infrastructure

Business services should inject `WebSocketMessagePublisher`. They should not inject `SimpMessagingTemplate` directly.

### 8.1 Example: Notification service sends a private notification

A notification payload belongs to the Notification service:

```java
package com.template.spring_service_template.notification.model;

public record OrderNotificationPayload(
        String orderId,
        String status,
        String message
) {}
```

The application service uses the shared publisher:

```java
package com.template.spring_service_template.notification.application;

import com.template.spring_service_template.infrastructureShared.websocket.contract.WebSocketMessagePublisher;
import com.template.spring_service_template.infrastructureShared.websocket.model.WebSocketMessage;
import com.template.spring_service_template.infrastructureShared.websocket.model.WebSocketMessageType;
import com.template.spring_service_template.notification.model.OrderNotificationPayload;
import org.springframework.stereotype.Service;

@Service
public class NotificationApplicationService {

    private final WebSocketMessagePublisher webSocketPublisher;

    public NotificationApplicationService(
            WebSocketMessagePublisher webSocketPublisher
    ) {
        this.webSocketPublisher = webSocketPublisher;
    }

    public void sendOrderStatusNotification(
            String userSubject,
            String orderId,
            String status
    ) {
        var payload = new OrderNotificationPayload(
                orderId,
                status,
                "Your order status has changed."
        );

        var message = WebSocketMessage.create(
                WebSocketMessageType.NOTIFICATION,
                "order.status.changed",
                payload
        );

        webSocketPublisher.sendToUser(
                userSubject,
                "notifications",
                message
        );
    }
}
```

The client subscribes to:

```text
/user/queue/notifications
```

The service passes the authenticated user's **subject**, not an arbitrary display name. That subject must match the principal name used by Spring's user-destination mechanism.

**Authorization requirement:** the Notification service must determine the correct recipient from trusted application data. Do not let a client choose another user's subject and then use that value as the notification recipient.

### 8.2 Example: Chat service broadcasts to a room

The Chat service owns the chat payload and chat rules:

```java
package com.template.spring_service_template.chat.model;

public record ChatMessagePayload(
        String messageId,
        String roomId,
        String senderSubject,
        String text
) {}
```

After validating the sender's access and saving the message, the application service can broadcast it:

```java
package com.template.spring_service_template.chat.application;

import com.template.spring_service_template.infrastructureShared.websocket.contract.WebSocketMessagePublisher;
import com.template.spring_service_template.infrastructureShared.websocket.model.WebSocketMessage;
import com.template.spring_service_template.infrastructureShared.websocket.model.WebSocketMessageType;
import com.template.spring_service_template.chat.model.ChatMessagePayload;
import org.springframework.stereotype.Service;

@Service
public class ChatApplicationService {

    private final WebSocketMessagePublisher webSocketPublisher;
    private final ChatMessageRepository chatMessageRepository;
    private final ChatRoomAuthorizationService roomAuthorizationService;

    public ChatApplicationService(
            WebSocketMessagePublisher webSocketPublisher,
            ChatMessageRepository chatMessageRepository,
            ChatRoomAuthorizationService roomAuthorizationService
    ) {
        this.webSocketPublisher = webSocketPublisher;
        this.chatMessageRepository = chatMessageRepository;
        this.roomAuthorizationService = roomAuthorizationService;
    }

    public void sendMessage(
            String roomId,
            String senderSubject,
            String text
    ) {
        roomAuthorizationService.requireMember(roomId, senderSubject);

        var saved = chatMessageRepository.save(
                roomId,
                senderSubject,
                text
        );

        var payload = new ChatMessagePayload(
                saved.id(),
                roomId,
                senderSubject,
                saved.text()
        );

        webSocketPublisher.sendToRoom(
                roomId,
                WebSocketMessage.create(
                        WebSocketMessageType.CHAT,
                        "chat.message.created",
                        payload
                )
        );
    }
}
```

`ChatMessageRepository` and `ChatRoomAuthorizationService` above represent Chat-service-owned components; they are illustrative application code, not classes included in the shared WebSocket module.

The order is intentional:

1. Authenticate the sender.
2. Verify room membership and tenant access.
3. Validate the message.
4. Persist the message.
5. Publish the real-time event.

For stronger delivery guarantees, publish after the database transaction commits, or use an outbox/event-driven approach. A WebSocket send is not a durable message queue and does not prove that every client received or stored the message.

### 8.3 Example: Orders service broadcasts a general status topic

```java
var message = WebSocketMessage.create(
        WebSocketMessageType.STATUS,
        "system.maintenance.status",
        new MaintenanceStatusPayload("SCHEDULED", "2026-12-10T02:00:00Z")
);

webSocketPublisher.sendToTopic("system.status", message);
```

Clients subscribe to:

```text
/topic/system.status
```

A topic is generally visible to every client allowed to subscribe to it. Never publish private user data, secrets, or tenant-restricted information to a broadly accessible topic.

---

## 9. Receiving client commands in a business service

The shared module configures the broker and inbound security interceptors. It does not define business `@MessageMapping` handlers.

A business service can expose a handler such as:

```java
package com.template.spring_service_template.chat.web;

import com.template.spring_service_template.chat.application.ChatApplicationService;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

@Controller
public class ChatWebSocketController {

    private final ChatApplicationService chatApplicationService;

    public ChatWebSocketController(ChatApplicationService chatApplicationService) {
        this.chatApplicationService = chatApplicationService;
    }

    @MessageMapping("chat.send")
    public void send(ChatSendRequest request, Authentication authentication) {
        String senderSubject = authentication.getName();

        chatApplicationService.sendMessage(
                request.roomId(),
                senderSubject,
                request.text()
        );
    }
}
```

Request DTO:

```java
public record ChatSendRequest(
        String roomId,
        String text
) {}
```

Because the configured application prefix is `/app`, a client publishes to `/app/chat.send`, and Spring routes it to `@MessageMapping("chat.send")`.

The example is a pattern to adapt to the project's actual Chat package, DTO validation, principal type, repository, and authorization services. The shared infrastructure does not create these business classes.

**Do not trust a `senderSubject` supplied in the request body.** Derive the sender identity from the authenticated `Authentication` supplied by the server. Also validate message length, content, room membership, tenant access, rate limits, and any moderation/business rules.

---

## 10. Destination conventions

The configured destination model is:

| Destination | Direction | Purpose |
|---|---|---|
| `/app/**` | Client → server | Application commands handled by `@MessageMapping` |
| `/topic/**` | Server → subscribed clients | Broadcast topics |
| `/queue/**` | Broker queue-style destination | Queue-style broker subscription |
| `/user/queue/**` | Server → one authenticated user identity | Private user notifications |
| `/topic/rooms/{roomId}` | Server → room subscribers | Room broadcast |

Examples:

```text
Client sends:       /app/chat.send
Client subscribes:  /topic/rooms/room-123
Client subscribes:  /user/queue/notifications

Server sends user:  subject + "notifications"
Server sends topic: "system.status"
Server sends room:  "room-123"
```

`/user` is a user-destination prefix handled by Spring. The publisher passes `/queue/notifications` to `convertAndSendToUser`; clients subscribe using `/user/queue/notifications`.

Avoid hardcoding destination strings throughout the whole codebase. As the application grows, define destination constants or typed event conventions within the owning business service, while keeping the shared publisher generic.

---

## 11. Security model: what is protected and what is not

There are multiple security layers. They solve different problems.

### Layer 1 — Origin control

`allowedOriginPatterns` restricts which browser origins may open the endpoint. This is a browser-origin control, not user authentication.

### Layer 2 — JWT authentication

The STOMP `CONNECT` frame must include a bearer token. The existing `JwtDecoder` and `JwtAuthenticationConverter` create the authenticated principal for the STOMP session.

### Layer 3 — Destination-level authorization

The default policy prevents unauthenticated SEND/SUBSCRIBE operations and prevents clients from sending directly to broker topics.

### Layer 4 — Business/resource authorization

The business service must still check access to the specific resource:

- Chat: Is this user a member of this room?
- Orders: Does this user own or have permission to view this order?
- Tenant data: Does the resource belong to the authenticated tenant?
- Admin dashboard: Does the principal have the required role/permission?
- Private notifications: Is the recipient subject selected from trusted server-side data?

This fourth layer is essential. The default policy currently permits any authenticated user to subscribe to any `/topic/**` destination. Therefore, it is not sufficient for private room topics or tenant-isolated data without additional checks.

### Tighten the default policy for production

The default policy is a coarse transport-level baseline. For a production system, replace or extend it with destination-aware rules. For example:

- Restrict which roles may publish to particular `/app/**` commands.
- Restrict which principal types may subscribe to admin topics.
- Reject unknown destination patterns.
- Enforce room membership and tenant ownership in the business service before publishing sensitive data.
- Consider a subscription authorization service that checks the requested resource before accepting SUBSCRIBE.

Do not implement room membership by trusting a room ID in the client message alone.

### Token expiration and long-lived connections

The JWT is validated when the STOMP `CONNECT` frame is processed. A WebSocket connection can remain open longer than the token's original lifetime. This implementation does not itself implement token refresh, forced disconnect on JWT expiry, or periodic re-authentication. Define an explicit policy for long-lived sessions, such as disconnecting at token expiry and requiring the client to reconnect with a fresh token.

---

## 12. Session registry: intended use and limitations

The session registry records connected sessions and allows lookups by subject.

Potential application uses include:

- Showing whether a user has an active connection on this application instance
- Operational diagnostics
- Counting local active sessions
- Building an administrative connection view

It should not be treated as the source of truth for authorization or as a durable presence database.

Current limitations:

- The registry is in-memory.
- Restarting the application clears it.
- In a multi-instance deployment, each instance sees only its own sessions.
- A subject may have multiple active sessions (for example, browser and mobile).
- Session registration is tied to Spring connection/disconnection events.

For distributed presence, use a shared store or broker-backed session/presence design and define expiry/heartbeat cleanup. Do not assume the local registry can find a user's sessions on another application instance.

---

## 13. Production architecture and scaling

### Current implementation

```text
Browser / Mobile
      |
      | WebSocket + STOMP
      v
Spring Boot instance
  - WebSocket endpoint
  - STOMP simple broker (in-memory)
  - local session registry
  - JWT + destination interceptors
```

This is appropriate for local development and initial single-instance testing.

### Multi-instance deployment

With multiple application instances, a local simple broker on instance A does not automatically broadcast to clients connected to instance B. Likewise, an in-memory session registry on A cannot see sessions on B.

A production multi-instance design needs a broker/relay or another shared fan-out mechanism, plus a distributed session/presence strategy if cross-instance presence is required.

Possible direction:

```text
                 Load Balancer
                 /            \
                v              v
          Spring A           Spring B
          WebSocket          WebSocket
              \                /
               \              /
                v            v
              Shared broker / relay
```

The exact broker choice and Spring configuration must be designed and tested for the deployment. The current module configures Spring's simple broker; it does not configure an external STOMP broker relay.

### Audio and video

This module is for application messaging and signaling, not media transport.

For actual audio/video:

- Use WebRTC or a dedicated media server for media streams.
- Use WebSocket for signaling, room coordination, presence, and call-control events.
- Do not send continuous audio/video media frames through this STOMP simple broker.

---

## 14. Reliability and delivery semantics

WebSocket delivery is real-time transport, not durable event storage.

A successful call to `sendToUser`, `sendToTopic`, or `sendToRoom` means the server handed the message to the configured messaging infrastructure. It does not guarantee that:

- The client was connected at that exact moment.
- The browser processed the frame.
- The client persisted the event.
- A disconnected client will receive it later.
- Every subscriber received the same event.

For important business events:

1. Persist the business change in the database.
2. Persist an outbox event in the same transaction when durable publication is required.
3. Publish the event after commit through the chosen event transport.
4. Let the Notification/real-time application service consume it.
5. Push a WebSocket update to currently connected clients.
6. Let clients recover missed state through a normal REST/API query when they reconnect.

For example, the Orders service should not rely on a WebSocket push as the only record that an order was shipped. The order status must be persisted independently.

---

## 15. Testing and verification checklist

### Build

Run from the project root:

```powershell
.\mvnw.cmd clean compile
```

A successful compile confirms Java compilation and dependency resolution. It does not prove that the running WebSocket broker behaves correctly.

### Runtime checks

Test against a running application:

1. Connect to the configured `/ws` endpoint.
2. Attempt STOMP `CONNECT` without an Authorization header — it should be rejected.
3. Attempt `CONNECT` with a malformed, expired, or invalid JWT — it should be rejected.
4. Connect with a valid user access token — the STOMP session should be authenticated.
5. Connect with a valid client access token if client principals are supported by the existing converter.
6. Attempt `SEND` to `/topic/system.status` — it should be rejected.
7. Attempt `SEND` to `/app/chat.send` — it should reach the application handler when authenticated.
8. Subscribe to `/topic/rooms/room-123` — the default policy permits the destination, but business-level room access still needs to be enforced.
9. Subscribe to `/user/queue/notifications`.
10. Trigger a server-side `sendToUser` call using the same subject as the authenticated principal name.
11. Verify the intended client receives the message.
12. Disconnect and verify the session is removed from the local registry.
13. Verify disallowed browser origins cannot open the endpoint.
14. Verify heartbeat and reconnect behavior with the actual frontend client.

### Security tests to add

- User A cannot access User B's private data.
- A user outside a room cannot receive that room's messages.
- A tenant cannot subscribe to another tenant's private channel.
- A client principal cannot access user-only destinations unless explicitly permitted.
- A user cannot spoof sender identity in the message body.
- Invalid/expired tokens cannot establish authenticated STOMP sessions.
- Token expiry during a long-lived connection follows the documented disconnect/re-authentication policy.

---

## 16. Common mistakes

| Mistake | Why it is wrong | Correct approach |
|---|---|---|
| Injecting `SimpMessagingTemplate` into every business service | Couples business code to Spring broker infrastructure | Inject `WebSocketMessagePublisher` |
| Sending JWT in the URL | URLs may be logged or exposed | Send it in STOMP CONNECT native headers |
| Assuming `/ws` being `permitAll()` makes messages public | Handshake permission is separate from STOMP authentication | Require valid JWT at CONNECT |
| Allowing every authenticated user into every room | Authentication does not prove room membership | Check membership in Chat service |
| Publishing private data to `/topic/**` | Topic subscribers may receive the broadcast | Use user destinations or enforce a private subscription policy |
| Treating WebSocket as durable messaging | Disconnected clients can miss messages | Persist events/state and provide REST recovery |
| Using the simple broker across multiple instances | It is local to each application process | Configure a shared broker/relay and distributed presence |
| Sending audio/video through STOMP | STOMP is not a media transport | Use WebRTC/media infrastructure; use WebSocket for signaling |

---

## 17. Recommended usage rules for this project

1. Keep all reusable WebSocket transport, broker, connection, and generic security infrastructure under `infrastructureShared/websocket`.
2. Keep chat, notification, order, dashboard, and other business DTOs and rules inside their owning services.
3. Business services inject `WebSocketMessagePublisher`, not `SimpMessagingTemplate`.
4. Client commands go to `/app/**`; clients never publish directly to `/topic/**` or `/queue/**`.
5. User-private server pushes use `sendToUser` and `/user/queue/**`.
6. Room pushes use `sendToRoom`, but the owning business service must authorize membership.
7. Treat the current simple broker and local session registry as single-instance infrastructure.
8. Use REST/API reads to recover state after reconnect; do not assume missed WebSocket frames are replayed.
9. Use service communication or an outbox for durable backend events; WebSocket is the client delivery channel.
10. Revisit token expiry, resource-level subscription authorization, distributed broker configuration, and session presence before production multi-instance deployment.

---

## 18. End-to-end example: order status update

This illustrates how the pieces cooperate:

```text
1. Customer places an order
       |
       v
2. Orders service persists the order
       |
       v
3. Order status changes to SHIPPED
       |
       v
4. Orders service publishes a durable integration event
   (when cross-service event delivery is required)
       |
       v
5. Notification service consumes the event
       |
       v
6. Notification service resolves the customer's subject
   from trusted order/customer data
       |
       v
7. Notification service creates WebSocketMessage
       |
       v
8. WebSocketMessagePublisher.sendToUser(subject, "notifications", message)
       |
       v
9. Spring routes it to /user/queue/notifications
       |
       v
10. Connected client receives the JSON envelope
       |
       v
11. UI updates the order status
```

The Orders service owns order state. The Notification service owns notification delivery policy. The shared WebSocket module owns the technical delivery mechanism. The client owns presentation and should query the API to recover authoritative state when necessary.

---

## 19. Final implementation status

This guide describes the shared WebSocket module delivered for this project, including its current simple-broker and in-memory-session-registry scope.

Before treating the feature as production-ready, verify all of the following in the actual project:

- `spring-boot-starter-websocket` is present in `pom.xml`.
- All source files compile with the project's Java 17 / Spring Boot 4.1.2 setup.
- `WebSocketLifecycleListener` uses the `Authentication` type-checking pattern shown above before calling `getPrincipal()`.
- The existing JWT converter produces an authenticated principal whose name matches the subject passed to `sendToUser`.
- The HTTP filter chain permits the configured handshake endpoint.
- The frontend origin list is environment-correct.
- Runtime tests confirm JWT rejection, SEND/SUBSCRIBE policy, private user delivery, and disconnect cleanup.
- Resource-level authorization is implemented in the business services.
- A distributed broker/session strategy is selected before deploying multiple application instances.

**Do not mark runtime verification complete solely because `clean compile` succeeds.** Compile verification and end-to-end WebSocket behavior are separate checks.
