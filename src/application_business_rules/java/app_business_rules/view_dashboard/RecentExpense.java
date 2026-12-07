package app_business_rules.view_dashboard;

import entities.users.CurrencyType;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * One expense shown in the recent expenses list.
 *
 * @param description what the expense was for
 * @param paidBy the name of the person who paid
 * @param amount the amount owed in USD
 * @param date when the expense was created
 * @param payerCurrency currency used by the payer
 * @param otherCurrency currency used by the other participant
 * @param expenseId the saved expense ID, if available
 * @param otherParticipantId the other participant, if available
 * @param status the current expense status, if available
 * @param otherName the other participant's display name, if available
 */
public record RecentExpense(
        String description, String paidBy, double amount, LocalDateTime date,
        CurrencyType payerCurrency, CurrencyType otherCurrency, UUID expenseId,
        UUID otherParticipantId, String status, String otherName) {
    public RecentExpense(String description, String paidBy, double amount, LocalDateTime date,
                         CurrencyType payerCurrency, CurrencyType otherCurrency) {
        this(description, paidBy, amount, date, payerCurrency, otherCurrency,
                null, null, null, null);
    }

    public RecentExpense(String description, String paidBy, double amount, LocalDateTime date) {
        this(description, paidBy, amount, date, CurrencyType.USD, CurrencyType.USD,
                null, null, null, null);
    }
}
