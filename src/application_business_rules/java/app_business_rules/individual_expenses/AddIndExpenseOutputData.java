package app_business_rules.individual_expenses;

import java.util.List;
import java.util.UUID;

/**
 * Result of splitting an expense into one-to-one expenses.
 *
 * @param expenseIds the unique identifiers of the generated expenses
 * @param description what the purchase was for
 * @param amount the entered amount in the payer's currency
 */
public record AddIndExpenseOutputData(
        List<UUID> expenseIds,
        String description,
        double amount) {
}
