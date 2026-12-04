package app_business_rules.view_dashboard;

/** Starts the view dashboard use case. */
public interface ViewDashboardInputBoundary {

    /**
     * Builds the dashboard for a user.
     *
     * @param input who the dashboard is for
     */
    void execute(ViewDashboardInputData input);
}
