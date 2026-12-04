package interface_adapters.view_dashboard;

import app_buisness_rules.view_dashboard.ViewDashboardInputBoundary;
import app_buisness_rules.view_dashboard.ViewDashboardInputData;
import java.util.UUID;

/** Starts the view dashboard use case. */
public class ViewDashboardController {

    /** The use case to run. */
    private final ViewDashboardInputBoundary interactor;

    /**
     * Creates the controller.
     *
     * @param interactor the use case to run
     */
    public ViewDashboardController(ViewDashboardInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Loads the dashboard for a user.
     *
     * @param userId the logged-in user
     */
    public void execute(UUID userId) {
        interactor.execute(new ViewDashboardInputData(userId));
    }
}
