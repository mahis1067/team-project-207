package entities.notifications;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entities.users.CurrencyType;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Tests the NotifNewExpenseAdded entity.
 */
class NotifNewExpenseAddedTest {

  private final UUID id = UUID.randomUUID();
  private final UUID senderId = UUID.randomUUID();
  private final UUID receiverId = UUID.randomUUID();
  private final UUID expenseId = UUID.randomUUID();
  private final Instant createdAt = Instant.parse("2026-11-30T12:00:00Z");
  private final NotifNewExpenseAdded notification =
      new NotifNewExpenseAdded(id, senderId, receiverId, false, createdAt,
          "alice", expenseId, "Dinner", 12.5);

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
    assertEquals(12.5, notification.getAmount());
  }

  /**
   * Tests that the notification reports its type and message.
   */
  @Test
  void describesItself() {
    assertEquals(NotificationType.NEW_EXPENSE_ADDED, notification.getType());
    assertEquals("alice added an expense: Dinner ($12.50 USD).", notification.getMessage());
  }

  @Test
  void describesExpenseInRecipientCurrency() {
    Map<CurrencyType, BigDecimal> rates = new EnumMap<>(CurrencyType.class);
    rates.put(CurrencyType.USD, BigDecimal.ONE);
    rates.put(CurrencyType.MXN, new BigDecimal("20"));

    assertEquals(
        "alice added an expense: Dinner ("
            + CurrencyType.MXN.formatAmount(250)
            + ").",
        notification.getMessage(CurrencyType.MXN, () -> rates));
  }

  /**
   * Tests that the payload holds the type-specific details.
   */
  @Test
  void payloadHoldsDetails() {
    assertEquals(Map.of(
            Notification.SENDER_USERNAME_KEY, "alice",
            Notification.EXPENSE_ID_KEY, expenseId,
            Notification.EXPENSE_NAME_KEY, "Dinner",
            Notification.AMOUNT_KEY, 12.5), notification.getPayload());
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
