package app_business_rules.load_notifications;

import entities.notifications.Notification;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Contains the result of loading an authenticated user's notifications. */
public final class LoadNotificationsOutputData {

    private final UUID receiverId;
    private final List<Notification> notifications;

    /**
     * Creates notification loading output data.
     *
     * @param receiverId the authenticated receiver's ID
     * @param notifications the loaded notifications
     */
    public LoadNotificationsOutputData(
            UUID receiverId, List<Notification> notifications) {
        this.receiverId = Objects.requireNonNull(receiverId);
        this.notifications = List.copyOf(notifications);
    }

    /**
     * Returns the receiver's ID.
     *
     * @return the receiver ID
     */
    public UUID getReceiverId() {
        return receiverId;
    }

    /**
     * Returns the loaded notifications.
     *
     * @return an unmodifiable notification list
     */
    public List<Notification> getNotifications() {
        return notifications;
    }
}
