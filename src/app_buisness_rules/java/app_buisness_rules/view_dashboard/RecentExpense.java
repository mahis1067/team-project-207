package app_buisness_rules.view_dashboard;

import java.time.LocalDateTime;

/**
 * One expense shown in the recent expenses list.
 *
 * @param description what the expense was for
 * @param paidBy the name of the person who paid
 * @param amount the total amount
 * @param date when the expense was created
 */
public record RecentExpense(String description, String paidBy,
                            double amount, LocalDateTime date) {
}
