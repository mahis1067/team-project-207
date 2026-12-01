package interface_adapters.load_notifications;

import app_business_rules.load_notifications.LoadNotificationsInputBoundary;
import java.util.Objects;

/** Handles requests to load notifications. */
public final class LoadNotificationsController {

    private final LoadNotificationsInputBoundary interactor;

    /**
     * Creates the notification loading controller.
     *
     * @param interactor the notification loading input boundary
     */
    public LoadNotificationsController(
            LoadNotificationsInputBoundary interactor) {
        this.interactor = Objects.requireNonNull(interactor);
    }

    /** Loads notifications for the authenticated user. */
    public void execute() {
        interactor.execute();
    }
}
