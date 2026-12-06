package interface_adapters.load_notifications;

import entities.notifications.NotificationType;
import entities.users.CurrencyType;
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
    UUID id, UUID senderId, NotificationType type, String message, Instant createdAt,
    UUID expenseId, String expenseName, double amount, CurrencyType senderCurrency,
    String expenseStatus) {

  /** Validates the required presentation fields. */
  public NotificationItem {
    Objects.requireNonNull(id);
    Objects.requireNonNull(type);
    Objects.requireNonNull(message);
    Objects.requireNonNull(createdAt);
  }

  public NotificationItem(
      UUID id, UUID senderId, NotificationType type, String message, Instant createdAt) {
    this(id, senderId, type, message, createdAt, null, null, 0, null, null);
  }
}
