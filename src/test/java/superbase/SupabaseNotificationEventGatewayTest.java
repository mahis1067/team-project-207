package superbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entities.expenses.Expense;
import entities.notifications.NotifFriendRequestDenied;
import entities.notifications.NotifNewExpenseAdded;
import entities.notifications.NotifNewFriendRequest;
import entities.notifications.Notification;
import entities.users.User;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Tests database notification mapping without requiring live Supabase. */
class SupabaseNotificationEventGatewayTest {

  @Test
  void friendRequestSentMapsTypeAndRecipients() {
    RecordingSink sink = new RecordingSink();
    UUID sender = UUID.randomUUID();
    UUID receiver = UUID.randomUUID();

    new SupabaseNotificationEventGateway(sink, id -> Optional.of("test-sender"))
        .friendRequestSent(sender, receiver);

    assertEquals(1, sink.count);
    assertEquals(sender, sink.sender);
    assertEquals(receiver, sink.receiver);
    assertEquals("NEW_FRIEND_REQUEST", sink.type);
    assertTrue(sink.payload.contains(sender.toString()));
    assertTrue(sink.payload.contains("\"senderUsername\":\"test-sender\""));
  }

  @Test
  void friendRequestDeniedMapsTypeAndRecipients() {
    RecordingSink sink = new RecordingSink();
    UUID denier = UUID.randomUUID();
    UUID requester = UUID.randomUUID();

    new SupabaseNotificationEventGateway(sink, id -> Optional.of("test-sender"))
        .friendRequestDenied(denier, requester);

    assertEquals(denier, sink.sender);
    assertEquals(requester, sink.receiver);
    assertEquals("FRIEND_REQUEST_DENIED", sink.type);
    assertEquals(1, sink.count);
    assertTrue(sink.payload.contains("\"senderUsername\":\"test-sender\""));
  }

  @Test
  void expenseAddedMapsReceiverAndEscapesDescription() {
    RecordingSink sink = new RecordingSink();
    User payer = user("payer");
    User other = user("other");
    UUID expenseId = UUID.randomUUID();
    Expense expense =
        new Expense(
            expenseId,
            "Pizza \"night\"\nwith friends",
            12.50,
            payer,
            payer,
            List.of(payer, other),
            LocalDateTime.now(),
            "pending");

    new SupabaseNotificationEventGateway(sink, id -> Optional.of("test-sender"))
        .expenseAdded(expense);

    assertEquals(1, sink.count);
    assertEquals(payer.getUserId(), sink.sender);
    assertEquals(other.getUserId(), sink.receiver);
    assertEquals("NEW_EXPENSE_ADDED", sink.type);
    assertTrue(sink.payload.contains(expenseId.toString()));
    assertTrue(sink.payload.contains("\"senderUsername\":\"payer\""));
    assertTrue(sink.payload.contains("\"expenseName\":"));
    assertFalse(sink.payload.contains("\"description\":"));

    Notification notification = mapCapturedNotification(sink);

    assertTrue(notification instanceof NotifNewExpenseAdded);

    NotifNewExpenseAdded mapped = (NotifNewExpenseAdded) notification;

    assertEquals(payer.getUsername(), mapped.getSenderUsername());
    assertEquals(expenseId, mapped.getExpenseId());
    assertEquals(payer.getUserId(), mapped.getSenderId());
    assertEquals(other.getUserId(), mapped.getReceiverId());
    assertTrue(sink.payload.contains("12.5"));
    assertTrue(sink.payload.contains("\\\"night\\\""));
    assertTrue(sink.payload.contains("\\nwith friends"));
    assertFalse(sink.payload.contains("night\"\nwith"));
  }

  @Test
  void sqlFailureIsWrappedWithOriginalCause() {
    SupabaseNotificationEventGateway gateway =
        new SupabaseNotificationEventGateway(
            (sender, receiver, type, payload) -> {
              throw new SQLException("Database unavailable.");
            },
            id -> Optional.of("test-sender"));

    IllegalStateException failure =
        assertThrows(
            IllegalStateException.class,
            () -> gateway.friendRequestSent(UUID.randomUUID(), UUID.randomUUID()));

    assertNotNull(failure.getCause());
    assertTrue(failure.getCause() instanceof SQLException);
  }

  @Test
  void invalidExpenseDoesNotWriteNotification() {
    RecordingSink sink = new RecordingSink();
    User payer = user("payer");
    Expense expense =
        new Expense(
            UUID.randomUUID(),
            "Invalid",
            5,
            payer,
            payer,
            List.of(payer, payer),
            LocalDateTime.now(),
            "pending");

    assertThrows(
        IllegalArgumentException.class,
        () ->
            new SupabaseNotificationEventGateway(sink, id -> Optional.of("test-sender"))
                .expenseAdded(expense));

    assertEquals(0, sink.count);
  }

  @Test
  void invalidFriendRequestUsersDoNotPublish() {
    RecordingSink sink = new RecordingSink();
    SupabaseNotificationEventGateway gateway =
        new SupabaseNotificationEventGateway(sink, id -> Optional.of("test-sender"));

    UUID user = UUID.randomUUID();

    assertThrows(IllegalArgumentException.class, () -> gateway.friendRequestSent(null, user));
    assertThrows(IllegalArgumentException.class, () -> gateway.friendRequestSent(user, null));
    assertThrows(IllegalArgumentException.class, () -> gateway.friendRequestSent(user, user));

    assertThrows(IllegalArgumentException.class, () -> gateway.friendRequestDenied(null, user));
    assertThrows(IllegalArgumentException.class, () -> gateway.friendRequestDenied(user, null));
    assertThrows(IllegalArgumentException.class, () -> gateway.friendRequestDenied(user, user));

    assertEquals(0, sink.count);
  }

  @Test
  void expenseWithNoPayerParticipantDoesNotPublish() {
    RecordingSink sink = new RecordingSink();
    User payer = user("payer");
    User first = user("first");
    User second = user("second");

    Expense expense =
        new Expense(
            UUID.randomUUID(),
            "Invalid participants",
            15.0,
            payer,
            payer,
            List.of(first, second),
            LocalDateTime.now(),
            "pending");

    assertThrows(
        IllegalArgumentException.class,
        () ->
            new SupabaseNotificationEventGateway(sink, id -> Optional.of("test-sender"))
                .expenseAdded(expense));

    assertEquals(0, sink.count);
  }

  @Test
  void expensePayloadEscapesBackslashesAndControlCharacters() {
    RecordingSink sink = new RecordingSink();
    User payer = user("payer");
    User other = user("other");

    Expense expense =
        new Expense(
            UUID.randomUUID(),
            "Path \\ receipt" + (char) 1,
            20.0,
            payer,
            payer,
            List.of(payer, other),
            LocalDateTime.now(),
            "pending");

    new SupabaseNotificationEventGateway(sink, id -> Optional.of("test-sender"))
        .expenseAdded(expense);

    assertEquals(1, sink.count);
    assertTrue(sink.payload.contains("\\\\ receipt"));
    assertTrue(sink.payload.contains("\\u0001"));
    assertFalse(sink.payload.contains(String.valueOf((char) 1)));
  }

  @Test
  void missingSenderUsernameDoesNotPublish() {
    RecordingSink sink = new RecordingSink();
    SupabaseNotificationEventGateway gateway =
        new SupabaseNotificationEventGateway(sink, id -> Optional.empty());

    assertThrows(
        IllegalStateException.class,
        () -> gateway.friendRequestSent(UUID.randomUUID(), UUID.randomUUID()));

    assertEquals(0, sink.count);
  }

  @Test
  void blankSenderUsernameDoesNotPublish() {
    RecordingSink sink = new RecordingSink();
    SupabaseNotificationEventGateway gateway =
        new SupabaseNotificationEventGateway(sink, id -> Optional.of("   "));

    assertThrows(
        IllegalStateException.class,
        () -> gateway.friendRequestDenied(UUID.randomUUID(), UUID.randomUUID()));

    assertEquals(0, sink.count);
  }

  @Test
  void usernameLookupFailurePreservesCause() {
    RecordingSink sink = new RecordingSink();
    SQLException cause = new SQLException("Lookup unavailable.");

    SupabaseNotificationEventGateway gateway =
        new SupabaseNotificationEventGateway(
            sink,
            id -> {
              throw cause;
            });

    IllegalStateException failure =
        assertThrows(
            IllegalStateException.class,
            () -> gateway.friendRequestSent(UUID.randomUUID(), UUID.randomUUID()));

    assertEquals(cause, failure.getCause());
    assertEquals(0, sink.count);
  }

  @Test
  void senderUsernameIsEscapedInPayload() {
    RecordingSink sink = new RecordingSink();
    UUID sender = UUID.randomUUID();
    UUID receiver = UUID.randomUUID();

    SupabaseNotificationEventGateway gateway =
        new SupabaseNotificationEventGateway(
            sink,
            id -> {
              assertEquals(sender, id);
              return Optional.of("Alice \"A\"\\test");
            });

    gateway.friendRequestSent(sender, receiver);

    assertEquals(1, sink.count);
    assertEquals(sender, sink.sender);
    assertEquals(receiver, sink.receiver);
    assertTrue(sink.payload.contains("\"senderUsername\":\"Alice \\\"A\\\"\\\\test\""));
  }

  @Test
  void invalidUsersDoNotTriggerUsernameLookup() {
    RecordingSink sink = new RecordingSink();

    SupabaseNotificationEventGateway gateway =
        new SupabaseNotificationEventGateway(
            sink,
            id -> {
              throw new AssertionError("Unexpected username lookup.");
            });

    UUID user = UUID.randomUUID();

    assertThrows(IllegalArgumentException.class, () -> gateway.friendRequestSent(user, user));

    assertThrows(IllegalArgumentException.class, () -> gateway.friendRequestDenied(null, user));

    assertEquals(0, sink.count);
  }

  @Test
  void newFriendRequestPayloadRoundTrip() {
    RecordingSink sink = new RecordingSink();
    UUID sender = UUID.randomUUID();
    UUID receiver = UUID.randomUUID();

    new SupabaseNotificationEventGateway(sink, id -> Optional.of("alice"))
        .friendRequestSent(sender, receiver);

    Notification notification = mapCapturedNotification(sink);

    assertTrue(notification instanceof NotifNewFriendRequest);

    NotifNewFriendRequest request = (NotifNewFriendRequest) notification;

    assertEquals("alice", request.getSenderUsername());
    assertEquals(sender, request.getSenderId());
    assertEquals(receiver, request.getReceiverId());
    assertEquals("alice sent you a friend request.", request.getMessage());
  }

  @Test
  void deniedFriendRequestPayloadRoundTrip() {
    RecordingSink sink = new RecordingSink();
    UUID denier = UUID.randomUUID();
    UUID requester = UUID.randomUUID();

    new SupabaseNotificationEventGateway(sink, id -> Optional.of("bob"))
        .friendRequestDenied(denier, requester);

    Notification notification = mapCapturedNotification(sink);

    assertTrue(notification instanceof NotifFriendRequestDenied);

    NotifFriendRequestDenied denied = (NotifFriendRequestDenied) notification;

    assertEquals("bob", denied.getSenderUsername());
    assertEquals(denier, denied.getSenderId());
    assertEquals(requester, denied.getReceiverId());
    assertEquals("bob denied your friend request.", denied.getMessage());
  }

  @Test
  void escapedUsernamePayloadRoundTrip() {
    RecordingSink sink = new RecordingSink();
    String username = "Alice \"A\"\\test\nUnicode: 中文";

    new SupabaseNotificationEventGateway(sink, id -> Optional.of(username))
        .friendRequestSent(UUID.randomUUID(), UUID.randomUUID());

    Notification notification = mapCapturedNotification(sink);

    assertTrue(notification instanceof NotifNewFriendRequest);

    NotifNewFriendRequest request = (NotifNewFriendRequest) notification;

    assertEquals(username, request.getSenderUsername());
  }

  private static Notification mapCapturedNotification(RecordingSink sink) {
    assertEquals(1, sink.count);

    UUID notificationId = UUID.randomUUID();
    Instant createdAt = Instant.parse("2026-11-30T12:00:00Z");

    SupabaseNotificationDao.NotificationRow row =
        new SupabaseNotificationDao.NotificationRow(
            notificationId, sink.sender, sink.type, sink.payload, sink.receiver, false, createdAt);

    Notification notification = NotificationRowMapper.toEntity(row);

    assertEquals(notificationId, notification.getId());
    assertEquals(createdAt, notification.getCreatedAt());
    assertFalse(notification.isRead());

    return notification;
  }

  private static User user(String username) {
    return new User(UUID.randomUUID(), username, "", "", "", new java.util.ArrayList<>());
  }

  private static class RecordingSink implements SupabaseNotificationEventGateway.NotificationSink {

    private int count;
    private UUID sender;
    private UUID receiver;
    private String type;
    private String payload;

    @Override
    public void send(UUID senderId, UUID receiverId, String notificationType, String payloadJson) {
      count++;
      sender = senderId;
      receiver = receiverId;
      type = notificationType;
      payload = payloadJson;
    }
  }
}
