package entities.notifications;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Tests the NotifExpenseConfirmed entity.
 */
class NotifExpenseConfirmedTest {

  private final UUID id = UUID.randomUUID();
  private final UUID senderId = UUID.randomUUID();
  private final UUID receiverId = UUID.randomUUID();
  private final UUID expenseId = UUID.randomUUID();
  private final Instant createdAt = Instant.parse("2026-11-30T12:00:00Z");
  private final NotifExpenseConfirmed notification =
      new NotifExpenseConfirmed(id, senderId, receiverId, false, createdAt,
          "alice", expenseId, "Dinner");

  /**
   * Tests that the constructor correctly initializes the notification.
   */
  @Test
  void constructorInitializesFields() {
    assertEquals(id, notification.getId());
    assertEquals(senderId, notification.getSenderId());
    assertEquals(receiverId, notification.getReceiverId());
    assertFalse(notification.isRead());
    assertEquals(createdAt, notification.getCreatedAt());
    assertEquals("alice", notification.getSenderUsername());
    assertEquals(expenseId, notification.getExpenseId());
    assertEquals("Dinner", notification.getExpenseName());
  }

  /**
   * Tests that the notification reports its type and message.
   */
  @Test
  void describesItself() {
    assertEquals(NotificationType.EXPENSE_CONFIRMED, notification.getType());
    assertEquals("alice confirmed the expense: Dinner.", notification.getMessage());
  }

  /**
   * Tests that the payload holds the type-specific details.
   */
  @Test
  void payloadHoldsDetails() {
    assertEquals(Map.of(
            Notification.SENDER_USERNAME_KEY, "alice",
            Notification.EXPENSE_ID_KEY, expenseId,
            Notification.EXPENSE_NAME_KEY, "Dinner"), notification.getPayload());
  }

  /**
   * Tests that marking the notification as read updates it.
   */
  @Test
  void markAsReadSetsRead() {
    notification.markAsRead();
    assertTrue(notification.isRead());
  }
}
