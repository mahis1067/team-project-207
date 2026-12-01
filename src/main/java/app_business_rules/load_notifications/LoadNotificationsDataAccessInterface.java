package app_business_rules.load_notifications;

import entities.notifications.Notification;
import java.util.List;
import java.util.UUID;

/** Defines persistence operations required to load notifications. */
public interface LoadNotificationsDataAccessInterface {

    /**
     * Loads unread notifications belonging to the receiver.
     *
     * @param receiverId the authenticated receiver's ID
     * @return unread notifications in chronological order
     * @throws IllegalStateException if notifications cannot be loaded
     */
    List<Notification> getUnreadNotifications(UUID receiverId);
}
