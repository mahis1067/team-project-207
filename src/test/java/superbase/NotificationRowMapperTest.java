package superbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entities.notifications.NotifExpenseConfirmed;
import entities.notifications.NotifExpenseDenied;
import entities.notifications.NotifExpensePaid;
import entities.notifications.NotifFriendRequestDenied;
import entities.notifications.NotifNewExpenseAdded;
import entities.notifications.NotifNewFriendRequest;
import entities.notifications.Notification;
import entities.notifications.NotificationType;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Tests conversion of persisted notification rows into domain entities. */
class NotificationRowMapperTest {

    private static final UUID ID = UUID.randomUUID();
    private static final UUID SENDER = UUID.randomUUID();
    private static final UUID RECEIVER = UUID.randomUUID();
    private static final UUID EXPENSE_ID = UUID.randomUUID();
    private static final Instant CREATED_AT =
            Instant.parse("2026-11-30T12:00:00Z");

    @Test
    void mapsNewFriendRequestAndPreservesMetadata() {
        Notification notification = NotificationRowMapper.toEntity(
                row("NEW_FRIEND_REQUEST", friendPayload()));

        NotifNewFriendRequest request = assertInstanceOf(
                NotifNewFriendRequest.class, notification);

        assertEquals(NotificationType.NEW_FRIEND_REQUEST,
                request.getType());
        assertEquals("alice", request.getSenderUsername());
        assertEquals(ID, request.getId());
        assertEquals(SENDER, request.getSenderId());
        assertEquals(RECEIVER, request.getReceiverId());
        assertEquals(CREATED_AT, request.getCreatedAt());
        assertTrue(request.isRead());
        assertEquals("alice sent you a friend request.",
                request.getMessage());
    }

    @Test
    void mapsDeniedFriendRequest() {
        Notification notification = NotificationRowMapper.toEntity(
                row("FRIEND_REQUEST_DENIED", friendPayload()));

        NotifFriendRequestDenied denied = assertInstanceOf(
                NotifFriendRequestDenied.class, notification);

        assertEquals("alice", denied.getSenderUsername());
        assertEquals(NotificationType.FRIEND_REQUEST_DENIED,
                denied.getType());
    }

    @Test
    void mapsNewExpenseWithCorrectValues() {
        Notification notification = NotificationRowMapper.toEntity(
                row("NEW_EXPENSE_ADDED", expensePayload()));

        NotifNewExpenseAdded expense = assertInstanceOf(
                NotifNewExpenseAdded.class, notification);

        assertEquals("alice", expense.getSenderUsername());
        assertEquals(EXPENSE_ID, expense.getExpenseId());
        assertEquals("Dinner", expense.getExpenseName());
        assertEquals(24.50, expense.getAmount(), 0.000001);
    }

    @Test
    void mapsConfirmedExpense() {
        Notification notification = NotificationRowMapper.toEntity(
                row("EXPENSE_CONFIRMED", expensePayload()));

        assertInstanceOf(NotifExpenseConfirmed.class, notification);
        assertEquals(NotificationType.EXPENSE_CONFIRMED,
                notification.getType());
    }

    @Test
    void mapsDeniedExpense() {
        Notification notification = NotificationRowMapper.toEntity(
                row("EXPENSE_DENIED", expensePayload()));

        assertInstanceOf(NotifExpenseDenied.class, notification);
        assertEquals(NotificationType.EXPENSE_DENIED,
                notification.getType());
    }

    @Test
    void mapsPaidExpense() {
        Notification notification = NotificationRowMapper.toEntity(
                row("EXPENSE_PAID", expensePayload()));

        assertInstanceOf(NotifExpensePaid.class, notification);
        assertEquals(NotificationType.EXPENSE_PAID,
                notification.getType());
    }

    @Test
    void decodesEscapedUsername() {
        String payload =
                "{\"senderUsername\":\"Alice \\\"A\\\"\\\\test\"}";

        NotifNewFriendRequest notification = assertInstanceOf(
                NotifNewFriendRequest.class,
                NotificationRowMapper.toEntity(
                        row("NEW_FRIEND_REQUEST", payload)));

        assertEquals("Alice \"A\"\\test",
                notification.getSenderUsername());
    }

    @Test
    void rejectsNullRow() {
        assertThrows(IllegalArgumentException.class,
                () -> NotificationRowMapper.toEntity(null));
    }

    @Test
    void rejectsEmptyPayload() {
        for (String payload : new String[] {null, "", "   "}) {
            assertThrows(IllegalArgumentException.class,
                    () -> NotificationRowMapper.toEntity(
                            row("NEW_FRIEND_REQUEST", payload)));
        }
    }

    @Test
    void rejectsMalformedJson() {
        for (String payload : new String[] {
            "{",
            "{\"senderUsername\":\"alice\"",
            "{senderUsername:'alice'}"
        }) {
            assertThrows(IllegalArgumentException.class,
                    () -> NotificationRowMapper.toEntity(
                            row("NEW_FRIEND_REQUEST", payload)));
        }
    }

    @Test
    void rejectsNonObjectPayload() {
        for (String payload : new String[] {
            "null", "[]", "\"alice\"", "123"
        }) {
            assertThrows(IllegalArgumentException.class,
                    () -> NotificationRowMapper.toEntity(
                            row("NEW_FRIEND_REQUEST", payload)));
        }
    }

    @Test
    void rejectsArrayContainingValidMapEntries() {
        String payload =
                "[[\"senderUsername\",\"alice\"]]";

        IllegalArgumentException failure = assertThrows(
                IllegalArgumentException.class,
                () -> NotificationRowMapper.toEntity(
                        row("NEW_FRIEND_REQUEST", payload)));

        assertEquals(
                "Notification payload must be a JSON object.",
                failure.getMessage());
    }

    @Test
    void rejectsInvalidFactoryContract() {
        assertThrows(IllegalArgumentException.class,
                () -> NotificationRowMapper.toEntity(
                        row("NEW_FRIEND_REQUEST", "{}")));

        assertThrows(IllegalArgumentException.class,
                () -> NotificationRowMapper.toEntity(
                        row("NEW_EXPENSE_ADDED", friendPayload())));

        assertThrows(IllegalArgumentException.class,
                () -> NotificationRowMapper.toEntity(
                        row("UNKNOWN_TYPE", friendPayload())));
    }

    private static String friendPayload() {
        return "{\"senderUsername\":\"alice\"}";
    }

    private static String expensePayload() {
        return "{\"senderUsername\":\"alice\","
                + "\"expenseId\":\"" + EXPENSE_ID + "\","
                + "\"expenseName\":\"Dinner\","
                + "\"amount\":24.50}";
    }

    private static SupabaseNotificationDao.NotificationRow row(
            String type, String payload) {
        return new SupabaseNotificationDao.NotificationRow(
                ID, SENDER, type, payload,
                RECEIVER, true, CREATED_AT);
    }
}
