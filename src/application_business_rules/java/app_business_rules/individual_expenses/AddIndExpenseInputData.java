package app_buisness_rules.individual_expenses;

import java.util.List;
import java.util.UUID;

/**
 * Information needed for splitting an expense across one-to-one expenses.
 *
 * @param otherParticipantIds the users sharing the expense with the payer
 * @param description what the purchase was for
 * @param amount the total purchase amount
 */
public record AddIndExpenseInputData(
        List<UUID> otherParticipantIds,
        String description,
        double amount) {
}
