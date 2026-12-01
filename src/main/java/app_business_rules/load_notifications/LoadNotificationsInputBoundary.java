package app_business_rules.load_notifications;

/** Defines the input boundary for loading notifications. */
public interface LoadNotificationsInputBoundary {

    /** Loads notifications for the authenticated user. */
    void execute();
}
