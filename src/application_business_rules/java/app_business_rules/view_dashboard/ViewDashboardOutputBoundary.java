package app_business_rules.view_dashboard;

/** Receives the result of the view dashboard use case. */
public interface ViewDashboardOutputBoundary {

    /**
     * Shows the calculated dashboard.
     *
     * @param output the totals, balances and recent expenses
     */
    void prepareSuccessView(ViewDashboardOutputData output);

    /**
     * Shows why the dashboard could not be built.
     *
     * @param error the message to show
     */
    void prepareFailView(String error);
}
