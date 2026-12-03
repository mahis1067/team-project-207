package entities.notifications;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Tests notification creation from persisted fields. */
class NotificationFactoryTest {

  private final UUID id = UUID.randomUUID();
  private final UUID senderId = UUID.randomUUID();
  private final UUID receiverId = UUID.randomUUID();
  private final UUID expenseId = UUID.randomUUID();
  private final Instant createdAt = Instant.parse("2026-11-30T12:00:00Z");

  /** Builds the subclass that matches each notification type. */
  @Test
  void fromRecordBuildsMatchingSubclass() {
    assertInstanceOf(NotifNewFriendRequest.class, create("NEW_FRIEND_REQUEST"));
    assertInstanceOf(NotifFriendRequestDenied.class, create("FRIEND_REQUEST_DENIED"));
    assertInstanceOf(NotifNewExpenseAdded.class, create("NEW_EXPENSE_ADDED"));
    assertInstanceOf(NotifExpenseConfirmed.class, create("EXPENSE_CONFIRMED"));
    assertInstanceOf(NotifExpenseDenied.class, create("EXPENSE_DENIED"));
    assertInstanceOf(NotifExpensePaid.class, create("EXPENSE_PAID"));
  }

  /** Preserves the shared fields and payload supplied to the factory. */
  @Test
  void fromRecordPreservesFields() {
    Notification notification = NotificationFactory.fromRecord(
        id, senderId, receiverId, "EXPENSE_PAID", expensePayload(), true, createdAt);

    assertEquals(id, notification.getId());
    assertEquals(senderId, notification.getSenderId());
    assertEquals(receiverId, notification.getReceiverId());
    assertEquals(NotificationType.EXPENSE_PAID, notification.getType());
    assertTrue(notification.isRead());
    assertEquals(createdAt, notification.getCreatedAt());
    assertEquals(expensePayload(), notification.getPayload());
  }

  /** Recreates a notification from the payload it produced. */
  @Test
  void payloadRoundTrips() {
    Notification original = new NotifNewExpenseAdded(
        id, senderId, receiverId, false, createdAt, "alice", expenseId, "Dinner", 12.5);

    Notification copy = NotificationFactory.fromRecord(
        id, senderId, receiverId, original.getType().name(), original.getPayload(),
        false, createdAt);

    assertEquals(original.getMessage(), copy.getMessage());
    assertEquals(original.getPayload(), copy.getPayload());
  }

  /** Accepts an expense ID stored as text, as it is after reading JSON. */
  @Test
  void fromRecordAcceptsTextExpenseId() {
    Map<String, Object> payload = expensePayload();
    payload.put(Notification.EXPENSE_ID_KEY, expenseId.toString());

    NotifExpensePaid notification = (NotifExpensePaid) NotificationFactory.fromRecord(
        id, senderId, receiverId, "EXPENSE_PAID", payload, false, createdAt);

    assertEquals(expenseId, notification.getExpenseId());
  }

  /** Rejects a type that is not a notification type. */
  @Test
  void fromRecordRejectsUnknownType() {
    assertThrows(IllegalArgumentException.class, () -> create("FRIEND_REQUEST"));
  }

  /** Rejects missing required fields. */
  @Test
  void fromRecordRejectsMissingFields() {
    assertThrows(IllegalArgumentException.class, () -> NotificationFactory.fromRecord(
        null, senderId, receiverId, "EXPENSE_PAID", expensePayload(), false, createdAt));
    assertThrows(IllegalArgumentException.class, () -> NotificationFactory.fromRecord(
        id, senderId, null, "EXPENSE_PAID", expensePayload(), false, createdAt));
    assertThrows(IllegalArgumentException.class, () -> NotificationFactory.fromRecord(
        id, senderId, receiverId, null, expensePayload(), false, createdAt));
    assertThrows(IllegalArgumentException.class, () -> NotificationFactory.fromRecord(
        id, senderId, receiverId, "EXPENSE_PAID", null, false, createdAt));
    assertThrows(IllegalArgumentException.class, () -> NotificationFactory.fromRecord(
        id, senderId, receiverId, "EXPENSE_PAID", expensePayload(), false, null));
  }

  /** Rejects a payload that is missing the sender's username. */
  @Test
  void fromRecordRejectsMissingUsername() {
    Map<String, Object> payload = expensePayload();
    payload.remove(Notification.SENDER_USERNAME_KEY);

    assertThrows(IllegalArgumentException.class, () -> NotificationFactory.fromRecord(
        id, senderId, receiverId, "EXPENSE_PAID", payload, false, createdAt));
  }

  /** Rejects an expense payload that is missing the amount. */
  @Test
  void fromRecordRejectsMissingAmount() {
    Map<String, Object> payload = expensePayload();
    payload.remove(Notification.AMOUNT_KEY);

    assertThrows(IllegalArgumentException.class, () -> NotificationFactory.fromRecord(
        id, senderId, receiverId, "EXPENSE_PAID", payload, false, createdAt));
  }

  /** Rejects an expense ID that is not a valid UUID. */
  @Test
  void fromRecordRejectsInvalidExpenseId() {
    Map<String, Object> payload = expensePayload();
    payload.put(Notification.EXPENSE_ID_KEY, "not-an-id");

    assertThrows(IllegalArgumentException.class, () -> NotificationFactory.fromRecord(
        id, senderId, receiverId, "EXPENSE_PAID", payload, false, createdAt));
  }

  private Notification create(String type) {
    return NotificationFactory.fromRecord(
        id, senderId, receiverId, type, expensePayload(), false, createdAt);
  }

  private Map<String, Object> expensePayload() {
    Map<String, Object> payload = new HashMap<>();
    payload.put(Notification.SENDER_USERNAME_KEY, "alice");
    payload.put(Notification.EXPENSE_ID_KEY, expenseId);
    payload.put(Notification.EXPENSE_NAME_KEY, "Dinner");
    payload.put(Notification.AMOUNT_KEY, 12.5);
    return payload;
  }
}
