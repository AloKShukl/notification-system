# Class Diagram

```mermaid
classDiagram
    class NotificationController {
        -NotificationService notificationService
        -NotificationLogRepository logRepository
        +send(NotificationRequest) NotificationResponse
        +history(Long userId) List~NotificationLog~
    }

    class NotificationService {
        -UserRepository userRepository
        -UserPreferenceRepository preferenceRepository
        -NotificationLogRepository logRepository
        -Map~Channel, ChannelProvider~ providersByChannel
        +process(NotificationRequest) NotificationResponse
        -dispatchToChannel(User, UserPreference, Channel, String, String) ChannelResult
        -persistLog(Long, String, String, Channel, NotificationStatus, String) void
    }

    class ChannelProvider {
        <<interface>>
        +supports() Channel
        +supports(Channel) boolean
        +send(User, String, String) void
    }

    class EmailChannelProvider {
        +supports() Channel
        +send(User, String, String) void
    }
    class SmsChannelProvider {
        +supports() Channel
        +send(User, String, String) void
    }
    class PushChannelProvider {
        +supports() Channel
        +send(User, String, String) void
    }
    class InAppChannelProvider {
        +supports() Channel
        +send(User, String, String) void
    }

    class ChannelDeliveryException {
        +ChannelDeliveryException(String)
    }

    class User {
        -Long id
        -String name
        -String email
        -UserPreference preference
    }

    class UserPreference {
        -Long id
        -Long userId
        -boolean emailOptIn
        -boolean smsOptIn
        -boolean pushOptIn
        -boolean inAppOptIn
        +isOptedIn(Channel) boolean
    }

    class NotificationLog {
        -Long id
        -Long recipientId
        -String title
        -String body
        -Channel channel
        -NotificationStatus status
        -String failureReason
        -LocalDateTime timestamp
    }

    class Channel {
        <<enumeration>>
        EMAIL
        SMS
        PUSH
        IN_APP
    }

    class NotificationStatus {
        <<enumeration>>
        SUCCESS
        FAILED
        SKIPPED_PREFERENCE
    }

    class NotificationRequest {
        -Long userId
        -String title
        -String body
        -Set~Channel~ channels
    }

    class NotificationResponse {
        -Long userId
        -String title
        -List~ChannelResult~ results
    }

    class ChannelResult {
        -Channel channel
        -NotificationStatus status
        -String detail
    }

    NotificationController --> NotificationService : uses
    NotificationController --> NotificationRequest : accepts
    NotificationController --> NotificationResponse : returns
    NotificationService --> ChannelProvider : routes to (Strategy)
    NotificationService --> User : reads
    NotificationService --> UserPreference : reads
    NotificationService --> NotificationLog : writes
    NotificationService --> ChannelResult : builds

    ChannelProvider <|.. EmailChannelProvider : implements
    ChannelProvider <|.. SmsChannelProvider : implements
    ChannelProvider <|.. PushChannelProvider : implements
    ChannelProvider <|.. InAppChannelProvider : implements
    ChannelProvider ..> ChannelDeliveryException : throws

    User "1" -- "1" UserPreference : has
    User "1" -- "many" NotificationLog : generates
    NotificationLog --> Channel : uses
    NotificationLog --> NotificationStatus : has
    UserPreference --> Channel : governs
```

**Design notes**

- `ChannelProvider` is a Strategy interface — one implementation per channel. `NotificationService` holds them in a `Map<Channel, ChannelProvider>` built at construction time, so routing a message is a simple map lookup instead of an `if/else` or `switch` block. Adding a 5th channel (e.g. WhatsApp) means adding one new `@Component` class; no existing code changes.
- `NotificationService` is the only class that talks to both the preference layer and the channel layer, which keeps "should this be sent" and "how is it sent" cleanly separated.
- DTOs (`NotificationRequest`, `NotificationResponse`, `ChannelResult`) are intentionally distinct from entities so the API contract can evolve independently of the persistence model.
