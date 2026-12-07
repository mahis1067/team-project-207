package app_business_rules.individual_expenses;

import java.util.List;
import java.util.UUID;

/**
 * Information needed to record one expense per selected friend.
 *
 * @param otherParticipantIds the users sharing the expense with the payer
 * @param description what the purchase was for
 * @param amount the purchase total when splitting, otherwise the amount each friend owes
 * @param split whether the payer and selected friends divide the purchase total equally
 */
public record AddIndExpenseInputData(
        List<UUID> otherParticipantIds,
        String description,
        double amount,
        boolean split) {

    public AddIndExpenseInputData(List<UUID> otherParticipantIds, String description, double amount) {
        this(otherParticipantIds, description, amount, true);
    }
}
