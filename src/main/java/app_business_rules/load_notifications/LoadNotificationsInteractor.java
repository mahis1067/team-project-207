package app_business_rules.load_notifications;

import app_business_rules.logout.SessionState;
import entities.notifications.Notification;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Loads unread notifications for the authenticated user. */
public final class LoadNotificationsInteractor
        implements LoadNotificationsInputBoundary {

    private final LoadNotificationsDataAccessInterface dataAccess;
    private final LoadNotificationsOutputBoundary presenter;
    private final SessionState sessionState;

    /**
     * Creates the notification loading interactor.
     *
     * @param dataAccess the notification data access boundary
     * @param presenter the notification output boundary
     * @param sessionState the authenticated session
     */
    public LoadNotificationsInteractor(
            LoadNotificationsDataAccessInterface dataAccess,
            LoadNotificationsOutputBoundary presenter,
            SessionState sessionState) {
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.presenter = Objects.requireNonNull(presenter);
        this.sessionState = Objects.requireNonNull(sessionState);
    }

    @Override
    public void execute() {
        UUID receiverId = sessionState.getCurrentUserId();

        if (receiverId == null) {
            presenter.prepareFailView(
                    "You must be logged in to view notifications.");
            return;
        }

        List<Notification> notifications;

        try {
            notifications = dataAccess.getUnreadNotifications(receiverId);
        } catch (IllegalStateException exception) {
            presenter.prepareFailView(
                    "Failed to load notifications.");
            return;
        }

        if (notifications == null) {
            presenter.prepareFailView(
                    "Failed to load notifications.");
            return;
        }

        for (Notification notification : notifications) {
            if (notification == null
                    || !receiverId.equals(notification.getReceiverId())
                    || notification.isRead()) {
                presenter.prepareFailView(
                        "Invalid notification data received.");
                return;
            }
        }

        if (!receiverId.equals(sessionState.getCurrentUserId())) {
            presenter.prepareFailView(
                    "Your session has changed.");
            return;
        }

        presenter.prepareSuccessView(
                new LoadNotificationsOutputData(
                        receiverId, notifications));
    }
}
