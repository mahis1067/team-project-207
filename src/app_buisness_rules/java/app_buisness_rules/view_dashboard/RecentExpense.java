package app_buisness_rules.view_dashboard;

import entities.users.CurrencyType;
import java.time.LocalDateTime;

/**
 * One expense shown in the recent expenses list.
 *
 * @param description what the expense was for
 * @param paidBy the name of the person who paid
 * @param amount the total amount
 * @param date when the expense was created
 * @param payerCurrency currency used by the payer
 * @param otherCurrency currency used by the other participant
 */
public record RecentExpense(
        String description, String paidBy, double amount, LocalDateTime date,
        CurrencyType payerCurrency, CurrencyType otherCurrency) {
    public RecentExpense(String description, String paidBy, double amount, LocalDateTime date) {
        this(description, paidBy, amount, date, CurrencyType.USD, CurrencyType.USD);
    }
}
