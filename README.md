# Unified Notification Routing System

A Spring Boot backend that receives a single notification
payload and routes it to Email, SMS, Push, and In-App channels, respecting each user's opt-in
preferences and logging every dispatch attempt for auditing.

## Tech Stack
- Java 17, Spring Boot 3.3 (Web, Data JPA, Validation)
- H2 in-memory database (swap the datasource properties for MySQL/Postgres in production)
- Lombok
- Apache Kafka (async email event processing)
- SendGrid (real email delivery)
- Spring WebSocket / STOMP (real-time client updates)
- JUnit 5 + Mockito + AssertJ for unit tests

## Architecture

```
Controller  -->  Service  -->  ChannelFactory  -->  NotificationChannel (interface)
                                                       ├── EmailChannel
                                                       ├── SmsChannel
                                                       ├── PushChannel
                                                       └── InAppChannel
```

**Strategy pattern for channels.** `NotificationChannel` is a single interface implemented by four
`@Component` beans, one per channel. `ChannelFactory` collects all of them into a map at startup
(Spring injects every bean implementing the interface into a `List<NotificationChannel>`
constructor argument). Adding a fifth channel later means adding one enum value, one boolean flag
on `UserPreference`, and one new class — no existing code changes.

**Preference enforcement lives in one place.** `NotificationService.routeOne()` checks
`UserPreference.isOptedIn(channel)` *before* ever touching a provider. If the user opted out, the
provider is never called — the result is recorded as `SKIPPED`, not `FAILED`, so skipped-by-choice
is distinguishable from an actual delivery error in the audit log.

**Every attempt is audited**, whether it was sent, failed, or skipped. One API call requesting 3
channels produces 3 rows in `notification_history`.

## Real-Time Email Delivery (Kafka + SendGrid + WebSocket)

EMAIL notifications are dispatched asynchronously rather than synchronously:

1. `POST /api/notifications` accepts the request, saves a `QUEUED` history row, and
   publishes an event to a Kafka topic (`email-notifications`) — the API responds
   immediately without waiting for the actual email to send.
2. A Kafka consumer (`EmailEventListener`) picks up the event, calls the real
   SendGrid API to send the email, and updates the history row to `SENT` or `FAILED`.
3. The final outcome is pushed live to any subscribed client over WebSocket
   (`/topic/notifications/{userId}`), so a client can see the real result without polling.

All other channels (SMS, Push, In-App) remain fully synchronous, since they don't
depend on a slow external network call the way email delivery does.

### Additional setup for this feature
- **Docker** (for local Kafka + Zookeeper): `docker compose up -d`
- **SendGrid account** with a verified sender and API key, set as an environment
  variable: `SENDGRID_API_KEY`
- See `docker-compose.yml` for the Kafka/Zookeeper configuration

## Data Model

- `users` — basic profile (username, email, phone)
- `user_preferences` — one row per user, boolean flag per channel. **Owner side** of the
  `User` ↔ `UserPreference` One-to-One relationship (holds `user_id` via `@JoinColumn`); `User`
  holds the inverse side via `mappedBy`.
- `notification_history` — one row per channel dispatch attempt. **Owner side** of the
  `User` ↔ `NotificationHistory` One-to-Many (holds `user_id` via `@JoinColumn`, standard for the
  Many side).

## Class Diagram

```mermaid
classDiagram
    class NotificationController {
        -NotificationService notificationService
        +send(NotificationRequest) NotificationResponse
        +history(userId) List~NotificationHistoryResponse~
    }

    class UserController {
        -UserService userService
        +createUser(UserRequest) User
        +getPreferences(id) UserPreference
        +updatePreferences(id, PreferenceRequest) UserPreference
    }

    class NotificationService {
        -UserRepository userRepository
        -UserPreferenceRepository userPreferenceRepository
        -NotificationHistoryRepository historyRepository
        -ChannelFactory channelFactory
        +dispatch(NotificationRequest) NotificationResponse
        -routeOne(user, preference, channel, title, body) ChannelResult
        -persistHistory(user, request, channel, result) void
        +getHistoryForUser(userId) List~NotificationHistoryResponse~
    }

    class ChannelFactory {
        -Map~Channel,NotificationChannel~ registry
        +get(Channel) Optional~NotificationChannel~
    }

    class NotificationChannel {
        <<interface>>
        +getChannel() Channel
        +send(User, title, body) ChannelResult
    }

    class EmailChannel
    class SmsChannel
    class PushChannel
    class InAppChannel

    class User {
        Long id
        String username
        String email
        String phoneNumber
    }

    class UserPreference {
        Long id
        boolean emailEnabled
        boolean smsEnabled
        boolean pushEnabled
        boolean inAppEnabled
        +isOptedIn(Channel) boolean
    }

    class NotificationHistory {
        Long id
        String title
        String body
        Channel channel
        DeliveryStatus status
        String statusDetail
        LocalDateTime timestamp
    }

    class Channel {
        <<enumeration>>
        EMAIL
        SMS
        PUSH
        IN_APP
    }

    class DeliveryStatus {
        <<enumeration>>
        SENT
        FAILED
        SKIPPED
    }

    NotificationController --> NotificationService
    UserController --> UserService
    NotificationService --> ChannelFactory
    NotificationService --> User
    NotificationService --> UserPreference
    NotificationService --> NotificationHistory
    ChannelFactory --> NotificationChannel
    NotificationChannel <|.. EmailChannel
    NotificationChannel <|.. SmsChannel
    NotificationChannel <|.. PushChannel
    NotificationChannel <|.. InAppChannel
    User "1" --> "0..1" UserPreference : preference (inverse, mappedBy)
    User "1" --> "0..*" NotificationHistory
    NotificationHistory --> Channel
    NotificationHistory --> DeliveryStatus
```

## Entity-Relationship Diagram

```mermaid
erDiagram
    USERS ||--o| USER_PREFERENCES : "has"
    USERS ||--o{ NOTIFICATION_HISTORY : "generates"

    USERS {
        bigint id PK
        varchar username UK
        varchar email UK
        varchar phone_number
    }

    USER_PREFERENCES {
        bigint id PK
        bigint user_id FK "owner side - unique"
        boolean email_enabled
        boolean sms_enabled
        boolean push_enabled
        boolean in_app_enabled
    }

    NOTIFICATION_HISTORY {
        bigint id PK
        bigint user_id FK
        varchar title
        varchar body
        varchar channel "EMAIL / SMS / PUSH / IN_APP"
        varchar status "SENT / FAILED / SKIPPED"
        varchar status_detail
        timestamp timestamp
    }
```

`user_preferences.user_id` is unique, enforcing the 1:1 cardinality at the DB level, not just in
application code. A live-rendered version with more commentary is also in `docs.html` — open it
directly in a browser if you'd rather not rely on GitHub's Mermaid rendering.

## Build, Run & Test Locally

### Prerequisites
- Java 17+
- Maven (or use your IDE's built-in Maven support)

### Build
```bash
mvn clean install
```

### Run
```bash
mvn spring-boot:run
```
Or run `NotificationSystemApplication.java` directly from your IDE.

The app starts on **`http://localhost:8080`** and seeds two demo users on first run:
- `alice` (id=1) — opted into every channel
- `bob` (id=2) — opted **out** of SMS, to demonstrate preference enforcement

H2 console (inspect the DB directly): `http://localhost:8080/h2-console`
JDBC URL: `jdbc:h2:mem:notificationdb`, user `sa`, empty password.

### Run automated tests
```bash
mvn test
```
- `NotificationServiceTest` — the core routing/preference logic, using Mockito to isolate the
  service from the database: dispatch to opted-in channels, skip opted-out channels, mixed
  requests handle each channel independently, unknown user throws, missing provider reports
  `FAILED`, default preference is created when none exists yet.
- `ChannelRoutingTest` — `UserPreference.isOptedIn()` per channel, each mock provider's
  success/failure behavior, and `ChannelFactory` resolving the correct provider per enum value.

### Test the endpoints manually

#### Option A — cURL

```bash
# 1. Confirm demo users seeded
curl http://localhost:8080/api/users

# 2. Check bob's preferences (smsEnabled should be false)
curl http://localhost:8080/api/users/2/preferences

# 3. Send to alice - all channels opted in, all come back SENT
curl -X POST http://localhost:8080/api/notifications \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"title":"Welcome","body":"Thanks for signing up!","channels":["EMAIL","SMS","PUSH","IN_APP"]}'

# 4. Send to bob requesting SMS - SMS comes back SKIPPED, others SENT
curl -X POST http://localhost:8080/api/notifications \
  -H "Content-Type: application/json" \
  -d '{"userId":2,"title":"Order Shipped","body":"Your order #4521 has shipped.","channels":["EMAIL","SMS","PUSH"]}'

# 5. View bob's audit history
curl http://localhost:8080/api/notifications/history/2

# 6. Validation error - missing required fields, expect 400
curl -X POST http://localhost:8080/api/notifications \
  -H "Content-Type: application/json" \
  -d '{"userId":1}'

# 7. Unknown user - expect 404
curl -X POST http://localhost:8080/api/notifications \
  -H "Content-Type: application/json" \
  -d '{"userId":999,"title":"Test","body":"Test","channels":["EMAIL"]}'
```

#### Option B — Postman

1. Set request method and URL (e.g. `POST http://localhost:8080/api/notifications`)
2. Go to the **Body** tab → select **raw** → change the type dropdown from "Text" to **JSON**
3. Paste the JSON payload (see examples above or in the API reference below)
4. Click **Send** and inspect the status code + response body

A ready-to-import request collection is also included as `requests.http` (works directly in
IntelliJ's built-in HTTP client, or can be adapted into a Postman collection).

## API Reference

### `POST /api/notifications`
Unified endpoint. Sends to every requested channel the user has opted into; skips the rest.

```json
{
  "userId": 2,
  "title": "Order Shipped",
  "body": "Your order #4521 has shipped.",
  "channels": ["EMAIL", "SMS", "PUSH"]
}
```

Response — note `bob` is opted out of SMS, so it's `SKIPPED` even though it was requested:
```json
{
  "userId": 2,
  "title": "Order Shipped",
  "results": [
    { "channel": "EMAIL", "status": "SENT",    "detail": "Dispatched to bob@example.com" },
    { "channel": "SMS",   "status": "SKIPPED", "detail": "User has opted out of SMS" },
    { "channel": "PUSH",  "status": "SENT",    "detail": "Push sent to userId 2" }
  ]
}
```

### `GET /api/notifications/history/{userId}`
Full audit trail for a user, most recent first.

### `POST /api/users`
Create a user. Body: `{ "username": "...", "email": "...", "phoneNumber": "..." }`. A default
all-opted-in preference row is created automatically.

### `GET /api/users` / `GET /api/users/{id}`
List / fetch users.

### `GET /api/users/{id}/preferences`
### `PUT /api/users/{id}/preferences`
Read or update a user's channel opt-ins. Body:
`{ "emailEnabled": true, "smsEnabled": false, "pushEnabled": true, "inAppEnabled": true }`
`NotificationRequest` uses `@NotNull` / `@NotBlank` / `@NotEmpty`. Validation failures, unknown
users, and unexpected errors are all caught centrally in `GlobalExceptionHandler`
(`@ControllerAdvice`) and returned as a consistent JSON error shape with a 4xx/5xx status.

## Project Structure
```
src/main/java/com/durgesh/notification/
├── controller/     REST endpoints
├── dto/             Request/response payloads + validation
├── entity/          JPA entities (User, UserPreference, NotificationHistory, enums)
├── repository/      Spring Data JPA repositories
├── service/         Business logic
│   └── channel/     Strategy pattern: NotificationChannel + 4 implementations + factory
├── exception/        Custom exceptions + @ControllerAdvice handler
└── config/           Startup demo-data seeder
```
