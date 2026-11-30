package entities.notifications;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Tells a user that another user added an expense they share. */
public class NotifNewExpenseAdded extends Notification {

  private final String senderUsername;
  private final UUID expenseId;
  private final String expenseName;
  private final double amount;

  /**
   * Creates a new expense notification.
   *
   * @param id             the unique identifier of this notification
   * @param senderId       the user who added the expense
   * @param receiverId     the user who receives the notification
   * @param read           whether the receiver has read the notification
   * @param createdAt      when the notification was created
   * @param senderUsername the username of the user who added the expense
   * @param expenseId      the unique identifier of the expense
   * @param expenseName    the description of the expense
   * @param amount         the expense amount
   */
  public NotifNewExpenseAdded(
      UUID id,
      UUID senderId,
      UUID receiverId,
      boolean read,
      Instant createdAt,
      String senderUsername,
      UUID expenseId,
      String expenseName,
      double amount) {
    super(id, senderId, receiverId, read, createdAt);
    this.senderUsername = senderUsername;
    this.expenseId = expenseId;
    this.expenseName = expenseName;
    this.amount = amount;
  }

  /**
   * Returns the username of the user who added the expense.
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

  /**
   * Returns the expense amount.
   *
   * @return the expense amount
   */
  public double getAmount() {
    return amount;
  }

  @Override
  public NotificationType getType() {
    return NotificationType.NEW_EXPENSE_ADDED;
  }

  @Override
  public String getMessage() {
    return String.format(
        "%s added an expense: %s ($%.2f).", senderUsername, expenseName, amount);
  }

  @Override
  public Map<String, Object> getPayload() {
    Map<String, Object> payload = new HashMap<>();
    payload.put(SENDER_USERNAME_KEY, senderUsername);
    payload.put(EXPENSE_ID_KEY, expenseId);
    payload.put(EXPENSE_NAME_KEY, expenseName);
    payload.put(AMOUNT_KEY, amount);
    return payload;
  }
}
