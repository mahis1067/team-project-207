package app_business_rules.view_dashboard;

import entities.expenses.Expense;
import java.util.List;
import java.util.UUID;

/** Gives the view dashboard use case the user's expenses. */
public interface ViewDashboardDataAccessInterface {

    /**
     * Finds every expense the user paid for or is part of.
     *
     * @param userId the user
     * @return the user's expenses, newest first
     */
    List<Expense> findExpensesFor(UUID userId);
}
