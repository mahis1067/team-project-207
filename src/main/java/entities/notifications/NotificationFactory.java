package entities.notifications;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Creates notification entities from persisted or application-provided data. */
public final class NotificationFactory {

  private NotificationFactory() {
  }

  /**
   * Creates the notification subclass that matches the stored type.
   *
   * @param id         the unique identifier of the notification
   * @param senderId   the user who caused the notification
   * @param receiverId the user who receives the notification
   * @param type       the name of a {@link NotificationType}
   * @param payload    the type-specific details, keyed by the
   *                   {@link Notification} payload key constants
   * @param read       whether the receiver has read the notification
   * @param createdAt  when the notification was created
   * @return the constructed notification
   * @throws IllegalArgumentException if a required field or payload value is
   *                                  missing, or the type is unknown
   */
  public static Notification fromRecord(
      UUID id,
      UUID senderId,
      UUID receiverId,
      String type,
      Map<String, Object> payload,
      boolean read,
      Instant createdAt) {
    if (id == null || receiverId == null || type == null
        || payload == null || createdAt == null) {
      throw new IllegalArgumentException(
          "ID, receiver ID, type, payload, and creation time cannot be null.");
    }

    String senderUsername = getText(payload, Notification.SENDER_USERNAME_KEY);
    NotificationType notificationType = NotificationType.valueOf(type);
    if (notificationType == NotificationType.NEW_FRIEND_REQUEST) {
      return new NotifNewFriendRequest(
          id, senderId, receiverId, read, createdAt, senderUsername);
    } else if (notificationType == NotificationType.FRIEND_REQUEST_DENIED) {
      return new NotifFriendRequestDenied(
          id, senderId, receiverId, read, createdAt, senderUsername);
    } else if (notificationType == NotificationType.NEW_EXPENSE_ADDED) {
      return new NotifNewExpenseAdded(
          id, senderId, receiverId, read, createdAt, senderUsername,
          getExpenseId(payload),
          getText(payload, Notification.EXPENSE_NAME_KEY),
          getAmount(payload));
    } else if (notificationType == NotificationType.EXPENSE_CONFIRMED) {
      return new NotifExpenseConfirmed(
          id, senderId, receiverId, read, createdAt, senderUsername,
          getExpenseId(payload),
          getText(payload, Notification.EXPENSE_NAME_KEY));
    } else if (notificationType == NotificationType.EXPENSE_DENIED) {
      return new NotifExpenseDenied(
          id, senderId, receiverId, read, createdAt, senderUsername,
          getExpenseId(payload),
          getText(payload, Notification.EXPENSE_NAME_KEY));
    } else if (notificationType == NotificationType.EXPENSE_PAID) {
      return new NotifExpensePaid(
          id, senderId, receiverId, read, createdAt, senderUsername,
          getExpenseId(payload),
          getText(payload, Notification.EXPENSE_NAME_KEY),
          getAmount(payload));
    } else {
      throw new IllegalArgumentException("Unknown notification type: " + type);
    }
  }

  private static String getText(Map<String, Object> payload, String key) {
    Object value = payload.get(key);
    if (value == null) {
      throw new IllegalArgumentException("Payload is missing " + key + ".");
    }
    return value.toString();
  }

  private static UUID getExpenseId(Map<String, Object> payload) {
    String text = getText(payload, Notification.EXPENSE_ID_KEY);
    return UUID.fromString(text);
  }

  private static double getAmount(Map<String, Object> payload) {
    String text = getText(payload, Notification.AMOUNT_KEY);
    return Double.parseDouble(text);
  }
}
