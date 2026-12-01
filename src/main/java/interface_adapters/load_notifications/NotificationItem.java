package interface_adapters.load_notifications;

import entities.notifications.NotificationType;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable presentation data for a notification.
 *
 * @param id the notification ID
 * @param senderId the sender ID
 * @param type the notification type
 * @param message the notification message
 * @param createdAt the creation time
 */
public record NotificationItem(
        UUID id,
        UUID senderId,
        NotificationType type,
        String message,
        Instant createdAt) {

    /** Validates the required presentation fields. */
    public NotificationItem {
        Objects.requireNonNull(id);
        Objects.requireNonNull(type);
        Objects.requireNonNull(message);
        Objects.requireNonNull(createdAt);
    }
}
