package entities.notifications;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Tells a user that another user confirmed an expense they share. */
public class NotifExpenseConfirmed extends Notification {

  private final String senderUsername;
  private final UUID expenseId;
  private final String expenseName;

  /**
   * Creates an expense confirmed notification.
   *
   * @param id             the unique identifier of this notification
   * @param senderId       the user who confirmed the expense
   * @param receiverId     the user who receives the notification
   * @param read           whether the receiver has read the notification
   * @param createdAt      when the notification was created
   * @param senderUsername the username of the user who confirmed the expense
   * @param expenseId      the unique identifier of the expense
   * @param expenseName    the description of the expense
   */
  public NotifExpenseConfirmed(
      UUID id,
      UUID senderId,
      UUID receiverId,
      boolean read,
      Instant createdAt,
      String senderUsername,
      UUID expenseId,
      String expenseName) {
    super(id, senderId, receiverId, read, createdAt);
    this.senderUsername = senderUsername;
    this.expenseId = expenseId;
    this.expenseName = expenseName;
  }

  /**
   * Returns the username of the user who confirmed the expense.
   *
   * @return the sender's username
   */
  public String getSenderUsername() {
    return senderUsername;
  }

  /**
   * Returns the expense's unique identifier.
   *
   * @return the unique identifier of the expense
   */
  public UUID getExpenseId() {
    return expenseId;
  }

  /**
   * Returns the expense description.
   *
   * @return what the expense was for
   */
  public String getExpenseName() {
    return expenseName;
  }

  @Override
  public NotificationType getType() {
    return NotificationType.EXPENSE_CONFIRMED;
  }

  @Override
  public String getMessage() {
    return senderUsername + " confirmed the expense: " + expenseName + ".";
  }

  @Override
  public Map<String, Object> getPayload() {
    Map<String, Object> payload = new HashMap<>();
    payload.put(SENDER_USERNAME_KEY, senderUsername);
    payload.put(EXPENSE_ID_KEY, expenseId);
    payload.put(EXPENSE_NAME_KEY, expenseName);
    return payload;
  }
}
