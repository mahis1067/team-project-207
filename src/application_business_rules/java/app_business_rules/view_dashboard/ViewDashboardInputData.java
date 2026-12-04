package app_business_rules.view_dashboard;

import java.util.UUID;

/**
 * Input for the view dashboard use case.
 *
 * @param userId the logged-in user whose dashboard to build
 */
public record ViewDashboardInputData(UUID userId) {
}
