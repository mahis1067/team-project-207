package interface_adapters.persistence;

import app_business_rules.load_notifications.LoadNotificationsDataAccessInterface;
import entities.notifications.Notification;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import superbase.SupabaseNotificationDao;

/** Loads notification entities from Supabase. */
public final class SupabaseLoadNotificationsDataAccess
        implements LoadNotificationsDataAccessInterface {

    private final SupabaseNotificationDao dao;

    /**
     * Creates the notification persistence adapter.
     *
     * @param dao the notification DAO
     */
    public SupabaseLoadNotificationsDataAccess(
            SupabaseNotificationDao dao) {
        this.dao = Objects.requireNonNull(dao);
    }

    @Override
    public List<Notification> getUnreadNotifications(UUID receiverId) {
        try {
            return dao.getUnreadNotifications(receiverId);
        } catch (SQLException | IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "Failed to load notifications.", exception);
        }
    }
}
