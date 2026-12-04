package interface_adapters.view_dashboard;

import entities.expenses.ExpenseFactory;
import entities.users.CurrencyType;
import app_business_rules.view_dashboard.FriendBalance;
import app_business_rules.view_dashboard.RecentExpense;
import app_business_rules.view_dashboard.ViewDashboardOutputBoundary;
import app_business_rules.view_dashboard.ViewDashboardOutputData;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Turns the dashboard numbers into text for the screen. */
public final class ViewDashboardPresenter
        implements ViewDashboardOutputBoundary {
    /** Date format used in the recent expenses list, e.g. 28/11/26. */
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yy");

    /** Receives the formatted text. */
    private final ViewDashboardViewModel viewModel;

    /**
     * Creates the presenter.
     *
     * @param viewModel receives the formatted text
     */
    public ViewDashboardPresenter(ViewDashboardViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(ViewDashboardOutputData output) {
        List<String> balances = new ArrayList<>();
        for (FriendBalance balance : output.balances()) {
            if (balance.amount() > 0) {
                balances.add(balance.name() + " owes you "
                        + accountMoney(balance.amount()));
            } else {
                balances.add("You owe " + balance.name() + " "
                        + accountMoney(-balance.amount()));
            }
        }

        List<String> recent = new ArrayList<>();
        for (RecentExpense expense : output.recentExpenses()) {
            String date = "";
            if (expense.date() != null) {
                date = " \u00B7 " + expense.date().format(DATE);
            }
            recent.add(expense.description() + " \u00B7 "
                    + recentMoney(expense) + " \u00B7 paid by "
                    + expense.paidBy() + date);
        }

        viewModel.setDashboard(
                accountMoney(output.youOwe()),
                accountMoney(output.owedToYou()),
                signedMoney(output.netBalance()),
                balances,
                recent,
                output.expensesToPay().stream().map(expense -> expense.description()
                        + " \u00B7 paid by " + expense.paidBy() + " \u00B7 "
                        + recentMoney(expense)).toList(),
                output.expensesCreated());
    }

    @Override
    public void prepareFailView(String error) {
        viewModel.setError(error);
    }

    private String accountMoney(double amount) {
        return formatMoney(amount, viewModel.getCurrencyType());
    }

    private String recentMoney(RecentExpense expense) {
        CurrencyType payerCurrency = expense.payerCurrency();
        String amount = formatMoney(expense.amount(), payerCurrency);
        if (payerCurrency != expense.otherCurrency()) {
            amount += " / " + formatMoney(expense.amount(), expense.otherCurrency());
        }
        return amount;
    }

    private static String formatMoney(double amount, CurrencyType currency) {
        try {
            return currency.formatAmount(
                    ExpenseFactory.convertAmount(amount, CurrencyType.USD, currency));
        } catch (IllegalStateException exception) {
            String reason = exception.getMessage() == null
                    ? "unknown exchange-rate error" : exception.getMessage();
            return CurrencyType.USD.formatAmount(amount)
                    + " (conversion unavailable: " + reason + ")";
        }
    }

    private String signedMoney(double amount) {
        if (amount < 0) {
            return "-" + accountMoney(-amount);
        }
        return accountMoney(amount);
    }
}
