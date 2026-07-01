# Notification System

Unified backend service that accepts a notification payload and routes it to a user's
opted-in channels (Email, SMS, Push, In-App). Built for the Indigold Backend Engineering
Assignment.

## Tech Stack

- Java 17, Spring Boot 3.2 (Web, Data JPA, Validation)
- MySQL as the application datastore (H2 is used only for the automated test suite — see Testing below)
- JUnit 5 + Mockito for unit tests, Spring's MockMvc for a controller-level integration test
- Lombok

## Architecture at a Glance

```
Client
  │  POST /api/notifications
  ▼
NotificationController          — single REST entry point, validates payload
  │
  ▼
NotificationService              — the "hub": preference check + routing
  │            │
  │            ▼
  │      UserPreference (DB)   — has the user opted into this channel?
  │
  ▼
ChannelProvider (interface)      — Strategy pattern, one impl per channel
  ├── EmailChannelProvider
  ├── SmsChannelProvider
  ├── PushChannelProvider
  └── InAppChannelProvider
  │
  ▼
NotificationLog (DB)             — every attempt (sent/failed/skipped) is audited
```

Full diagrams: [`docs/class-diagram.md`](docs/class-diagram.md) ·
[`docs/er-diagram.md`](docs/er-diagram.md) (render natively on GitHub).

### Key design decisions

- **Strategy pattern for channels.** `ChannelProvider` is an interface; each channel is a
  separate Spring bean. `NotificationService` looks providers up by `Channel` in a map built
  once at startup. Adding a 5th channel means writing one new class — the service, controller,
  and routing logic never change.
- **Preference check happens before the provider is ever called.** If a user has opted out of
  a channel, the corresponding `ChannelProvider.send(...)` is never invoked, even if the caller
  explicitly requested that channel in the payload. This is covered by dedicated unit tests.
- **Fail-closed on missing preferences.** If a user has no preference row at all (shouldn't
  happen in normal operation, since one is created alongside the user), the service treats every
  channel as opted-out rather than silently sending — consent is opt-in, not assumed.
- **One log row per (notification, channel).** A single request for 3 channels produces 3 audit
  rows, each with its own status (`SUCCESS`, `FAILED`, or `SKIPPED_PREFERENCE`), so the audit
  trail is precise, not just "the request happened."
- **Mock providers, real plumbing.** Each `ChannelProvider` simulates its dispatch with a log
  line (as the assignment asks) but the surrounding contract — interface, error handling,
  DI — is exactly what you'd keep if you swapped in a real SES/Twilio/FCM client later.

## Project Structure

```
src/main/java/com/indigold/notification/
├── NotificationSystemApplication.java
├── entity/            User, UserPreference, NotificationLog, Channel, NotificationStatus
├── dto/                NotificationRequest, NotificationResponse, ChannelResult
├── repository/         Spring Data JPA repositories
├── service/
│   ├── NotificationService.java     ← core routing + preference logic
│   └── channel/                     ← ChannelProvider + 4 implementations
├── controller/          NotificationController
├── exception/            GlobalExceptionHandler, ResourceNotFoundException
└── config/               DataSeeder (creates 2 demo users on startup)
```

## Database Configuration

This project is pre-configured to use MySQL as its datastore. Connection settings live in
`src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/INDIAGOLD?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC
spring.datasource.username=root
spring.datasource.password=12345678
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.jpa.hibernate.ddl-auto=update
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect
```

`createDatabaseIfNotExist=true` means you don't need to manually create the `INDIAGOLD`
schema — MySQL will create it on first connection as long as the `root` user has
permission to do so. Tables (`users`, `user_preferences`, `notification_logs`) are then
created/updated automatically by Hibernate (`ddl-auto=update`) on every startup — you do
not need to run any SQL by hand. A reference copy of the resulting schema (for review, or
if you ever want to create the tables manually) is at [`docs/schema.sql`](docs/schema.sql).

> **One correction made to the properties you supplied:** `org.hibernate.dialect.MySQL57Dialect`
> was removed in Hibernate 6 (which Spring Boot 3.2 uses) and throws a `ClassNotFoundException`
> at startup. It's replaced with `org.hibernate.dialect.MySQLDialect`, which auto-detects your
> MySQL version. Everything else — URL, username, password, driver class — is exactly what you
> provided.

**Before you run:** make sure a local MySQL server is running on `localhost:3306` and that
`root` / `12345678` are valid credentials on your machine. If your local setup differs,
just edit the four `spring.datasource.*` lines.

## Import into Eclipse

1. `File → Import → Maven → Existing Maven Projects`
2. Browse to the unzipped `notification-system` folder, select it, click **Finish**.
3. Eclipse (via m2e) will read `pom.xml` and download all dependencies automatically — this
   requires internet access on first import.
4. Right-click the project → `Run As → Maven Build...` → Goals: `spring-boot:run`
   (or right-click `NotificationSystemApplication.java` → `Run As → Java Application`).
5. Confirm MySQL is running first — the app connects to it at startup.

## Build, Run, Test (command line)

### Prerequisites
- JDK 17+
- Maven 3.8+
- A running MySQL server on `localhost:3306`

### Run locally
```bash
mvn spring-boot:run
```
The app starts on `http://localhost:8080` (the assignment's port 8085 is left commented
out in `application.properties`, exactly as you supplied it — uncomment `server.port=8085`
if you want that port instead). On first boot, `DataSeeder` creates two demo users directly
in your `INDIAGOLD` database:

| id | name        | email             | opted OUT of |
|----|-------------|-------------------|---------------|
| 1  | Alice Sharma| alice@example.com | (nothing — all channels on) |
| 2  | Bob Verma   | bob@example.com   | SMS, IN_APP |

(`DataSeeder` only seeds when the `users` table is empty, so it's safe to restart the app
without duplicating rows.)

### Run the tests
```bash
mvn test
```
Tests run against an in-memory **H2** database (configured separately in
`src/test/resources/application.properties`), not your real MySQL data — this keeps
`mvn test` fast, self-contained, and guarantees your `INDIAGOLD` database is never touched
or polluted by test runs. This runs:
- `NotificationServiceTest` — pure unit tests (Mockito, no Spring context) covering the routing
  and preference logic: opted-out channels are skipped, opted-in channels dispatch, provider
  failures are recorded as `FAILED`, every attempt is persisted, unknown users are rejected.
- `NotificationControllerTest` — a Spring Boot slice test hitting the real endpoint via
  MockMvc against H2, verifying validation (`400`), unknown user (`404`), and the full
  skip/dispatch flow end-to-end.

### Build a runnable jar
```bash
mvn clean package
java -jar target/notification-system-1.0.0.jar
```

## API Reference

### `POST /api/notifications`
Send a notification to one or more channels for a user.

**Request body**
```json
{
  "userId": 1,
  "title": "Order Shipped",
  "body": "Your order #1234 has shipped and will arrive in 3 days.",
  "channels": ["EMAIL", "SMS", "PUSH"]
}
```

**Response `200 OK`**
```json
{
  "userId": 1,
  "title": "Order Shipped",
  "results": [
    { "channel": "EMAIL", "status": "SUCCESS", "detail": "Dispatched" },
    { "channel": "SMS", "status": "SUCCESS", "detail": "Dispatched" },
    { "channel": "PUSH", "status": "SUCCESS", "detail": "Dispatched" }
  ]
}
```

**Validation error `400 Bad Request`** — missing required field:
```json
{
  "timestamp": "2026-07-01T10:15:00",
  "status": 400,
  "error": "Validation Failed",
  "fieldErrors": { "userId": "userId is required" }
}
```

**Unknown user `404 Not Found`**

### `GET /api/notifications/history/{userId}`
Returns the full audit trail (all channel attempts, newest first) for a user.

## Try it with curl

Send to Alice (opted into everything) — all three channels succeed:
```bash
curl -X POST http://localhost:8080/api/notifications \
  -H "Content-Type: application/json" \
  -d '{
        "userId": 1,
        "title": "Welcome!",
        "body": "Thanks for signing up.",
        "channels": ["EMAIL", "SMS", "PUSH"]
      }'
```

Send to Bob (opted OUT of SMS and IN_APP) — watch SMS get skipped even though it's requested:
```bash
curl -X POST http://localhost:8080/api/notifications \
  -H "Content-Type: application/json" \
  -d '{
        "userId": 2,
        "title": "Flash Sale",
        "body": "50% off for the next hour.",
        "channels": ["EMAIL", "SMS", "IN_APP"]
      }'
```
Expected: `EMAIL` → `SUCCESS`, `SMS` → `SKIPPED_PREFERENCE`, `IN_APP` → `SKIPPED_PREFERENCE`.

Trigger a validation error (missing `body`):
```bash
curl -X POST http://localhost:8080/api/notifications \
  -H "Content-Type: application/json" \
  -d '{ "userId": 1, "title": "Oops", "channels": ["EMAIL"] }'
```

Fetch Bob's audit history:
```bash
curl http://localhost:8080/api/notifications/history/2
```

### Postman
Import as a raw request collection, or just paste the curl commands above into Postman's
"Import → Raw text" — it converts curl to a request automatically.

## Possible Extensions (out of scope for this assignment)
- Real provider integrations (SES/SendGrid, Twilio, FCM/APNs) behind the same `ChannelProvider` interface
- Async dispatch via a message queue so the API returns immediately and channels fan out in the background
- User registration/preference-update endpoints (currently seeded via `DataSeeder` for demo purposes)
- Retry policy with backoff for `FAILED` deliveries
