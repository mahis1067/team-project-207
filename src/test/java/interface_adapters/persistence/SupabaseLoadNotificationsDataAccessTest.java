package interface_adapters.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import entities.notifications.NotifNewFriendRequest;
import entities.notifications.Notification;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import superbase.SupabaseNotificationDao;

/** Tests the notification persistence boundary adapter. */
class SupabaseLoadNotificationsDataAccessTest {

    private static final UUID RECEIVER = UUID.randomUUID();

    @Test
    void delegatesToDaoWithCorrectReceiver() {
        Notification notification = new NotifNewFriendRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                RECEIVER,
                false,
                Instant.now(),
                "alice");

        SupabaseNotificationDao dao =
                new SupabaseNotificationDao(null) {
                    @Override
                    public List<Notification> getUnreadNotifications(
                            UUID receiverId) {
                        assertEquals(RECEIVER, receiverId);
                        return List.of(notification);
                    }
                };

        List<Notification> result =
                new SupabaseLoadNotificationsDataAccess(dao)
                        .getUnreadNotifications(RECEIVER);

        assertEquals(1, result.size());
        assertSame(notification, result.get(0));
    }

    @Test
    void emptyDaoResultIsPreserved() {
        SupabaseNotificationDao dao =
                new SupabaseNotificationDao(null) {
                    @Override
                    public List<Notification> getUnreadNotifications(
                            UUID receiverId) {
                        return List.of();
                    }
                };

        assertEquals(List.of(),
                new SupabaseLoadNotificationsDataAccess(dao)
                        .getUnreadNotifications(RECEIVER));
    }

    @Test
    void sqlFailureIsTranslatedAndCausePreserved() {
        SQLException cause = new SQLException("Database unavailable.");

        SupabaseNotificationDao dao =
                new SupabaseNotificationDao(null) {
                    @Override
                    public List<Notification> getUnreadNotifications(
                            UUID receiverId) throws SQLException {
                        throw cause;
                    }
                };

        IllegalStateException failure = assertThrows(
                IllegalStateException.class,
                () -> new SupabaseLoadNotificationsDataAccess(dao)
                        .getUnreadNotifications(RECEIVER));

        assertEquals("Failed to load notifications.",
                failure.getMessage());
        assertSame(cause, failure.getCause());
    }

    @Test
    void invalidPayloadFailureIsTranslatedAndCausePreserved() {
        IllegalArgumentException cause =
                new IllegalArgumentException("Invalid payload.");

        SupabaseNotificationDao dao =
                new SupabaseNotificationDao(null) {
                    @Override
                    public List<Notification> getUnreadNotifications(
                            UUID receiverId) {
                        throw cause;
                    }
                };

        IllegalStateException failure = assertThrows(
                IllegalStateException.class,
                () -> new SupabaseLoadNotificationsDataAccess(dao)
                        .getUnreadNotifications(RECEIVER));

        assertSame(cause, failure.getCause());
    }

    @Test
    void constructorRejectsNullDao() {
        assertThrows(NullPointerException.class,
                () -> new SupabaseLoadNotificationsDataAccess(null));
    }
}
