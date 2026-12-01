package app_business_rules.load_notifications;

/** Defines the presentation boundary for notification loading. */
public interface LoadNotificationsOutputBoundary {

    /**
     * Presents successfully loaded notifications.
     *
     * @param outputData the loaded notification data
     */
    void prepareSuccessView(LoadNotificationsOutputData outputData);

    /**
     * Presents a notification loading failure.
     *
     * @param errorMessage the error message
     */
    void prepareFailView(String errorMessage);
}
