package app_business_rules.individual_expenses;

import java.util.UUID;

/**
 * Result of updating a one-to-one expense.
 *
 * @param expenseId the unique identifier of the expense
 * @param description what the purchase was for
 * @param amount the amount owed by the friend
 */
public record UpdateIndExpenseOutputData(
        UUID expenseId,
        String description,
        double amount) {
}
