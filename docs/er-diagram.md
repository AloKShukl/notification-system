# Entity-Relationship Diagram

```mermaid
erDiagram
    USERS ||--|| USER_PREFERENCES : "has"
    USERS ||--o{ NOTIFICATION_LOGS : "generates"

    USERS {
        bigint id PK
        varchar name
        varchar email UK
    }

    USER_PREFERENCES {
        bigint user_id PK "FK -> USERS.id"
        boolean email_opt_in
        boolean sms_opt_in
        boolean push_opt_in
        boolean in_app_opt_in
    }

    NOTIFICATION_LOGS {
        bigint id PK
        bigint recipient_id FK "-> USERS.id"
        varchar title
        varchar body
        varchar channel "EMAIL / SMS / PUSH / IN_APP"
        varchar status "SUCCESS / FAILED / SKIPPED_PREFERENCE"
        varchar failure_reason
        timestamp timestamp
    }
```

**Design notes**

- `USER_PREFERENCES` uses a **shared primary key** with `USERS` (`user_id` is both PK and FK) via JPA's `@MapsId`. This enforces exactly one preference row per user at the schema level (true 1:1), instead of a separate surrogate key plus a unique constraint.
- `NOTIFICATION_LOGS` is intentionally denormalized (it stores `title`/`body` alongside the channel/status) so the audit trail is a complete, self-contained record of what was sent, even if the user or their preferences change later.
- One row is written per **(notification, channel)** pair — a single API call requesting 3 channels produces 3 log rows — so the history endpoint (`GET /api/notifications/history/{userId}`) gives a precise per-channel audit trail, not just a per-request one.
