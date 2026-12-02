package entities.notifications;

import entities.users.CurrencyType;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Represents a message sent to a user about an event involving another user.
 */
public abstract class Notification {

  /** Payload key for the username of the user who caused the notification. */
  public static final String SENDER_USERNAME_KEY = "senderUsername";

  /** Payload key for the identifier of the related expense. */
  public static final String EXPENSE_ID_KEY = "expenseId";

  /** Payload key for the description of the related expense. */
  public static final String EXPENSE_NAME_KEY = "expenseName";

  /** Payload key for the amount of the related expense. */
  public static final String AMOUNT_KEY = "amount";

  private final UUID id;
  private final UUID senderId;
  private final UUID receiverId;
  private boolean read;
  private final Instant createdAt;

  /**
   * Creates a notification.
   *
   * @param id         the unique identifier of this notification
   * @param senderId   the user who caused the notification
   * @param receiverId the user who receives the notification
   * @param read       whether the receiver has read the notification
   * @param createdAt  when the notification was created
   */
  protected Notification(
      UUID id,
      UUID senderId,
      UUID receiverId,
      boolean read,
      Instant createdAt) {
    this.id = id;
    this.senderId = senderId;
    this.receiverId = receiverId;
    this.read = read;
    this.createdAt = createdAt;
  }

  /**
   * Returns the kind of event this notification is about.
   *
   * @return the notification type
   */
  public abstract NotificationType getType();

  /**
   * Returns the text shown to the receiver.
   *
   * @return the notification message
   */
  public abstract String getMessage();

  /**
   * Returns this notification message formatted in a user's preferred currency.
   *
   * @param currencyType the currency to use for display
   * @return the formatted message
   */
  public String getMessage(CurrencyType currencyType) {
    return getMessage();
  }

  /**
   * Returns the details specific to this kind of notification.
   *
   * @return the notification details, keyed by the payload key constants
   */
  public abstract Map<String, Object> getPayload();

  /**
   * Marks this notification as read by the receiver.
   */
  public void markAsRead() {
    read = true;
  }

  /**
   * Returns the notification's unique identifier.
   *
   * @return the unique identifier of this notification
   */
  public UUID getId() {
    return id;
  }

  /**
   * Returns the sender's unique identifier.
   *
   * @return the user who caused the notification
   */
  public UUID getSenderId() {
    return senderId;
  }

  /**
   * Returns the receiver's unique identifier.
   *
   * @return the user who receives the notification
   */
  public UUID getReceiverId() {
    return receiverId;
  }

  /**
   * Returns whether the notification has been read.
   *
   * @return true if the receiver has read the notification
   */
  public boolean isRead() {
    return read;
  }

  /**
   * Returns the time the notification was created.
   *
   * @return when the notification was created
   */
  public Instant getCreatedAt() {
    return createdAt;
  }
}
