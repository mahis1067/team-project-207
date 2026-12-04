package app_buisness_rules.view_dashboard;

import java.util.List;

/**
 * Everything the dashboard shows.
 *
 * @param youOwe total the user owes other people
 * @param owedToYou total other people owe the user
 * @param netBalance owedToYou minus youOwe
 * @param balances how much each friend and the user owe each other
 * @param recentExpenses the user's latest expenses, newest first
 * @param expensesToPay confirmed expenses the user owes, newest first
 */
public record ViewDashboardOutputData(double youOwe,
                                      double owedToYou,
                                      double netBalance,
                                      List<FriendBalance> balances,
                                      List<RecentExpense> recentExpenses,
                                      List<RecentExpense> expensesToPay,
                                      List<RecentExpense> expensesCreated) {

    public ViewDashboardOutputData(double youOwe, double owedToYou, double netBalance,
                                   List<FriendBalance> balances,
                                   List<RecentExpense> recentExpenses) {
        this(youOwe, owedToYou, netBalance, balances, recentExpenses, List.of(), List.of());
    }

    public ViewDashboardOutputData(double youOwe, double owedToYou, double netBalance,
                                   List<FriendBalance> balances,
                                   List<RecentExpense> recentExpenses,
                                   List<RecentExpense> expensesToPay) {
        this(youOwe, owedToYou, netBalance, balances, recentExpenses, expensesToPay, List.of());
    }

    /** Stores copies of the lists so they can't be changed later. */
    public ViewDashboardOutputData {
        balances = List.copyOf(balances);
        recentExpenses = List.copyOf(recentExpenses);
        expensesToPay = List.copyOf(expensesToPay);
        expensesCreated = List.copyOf(expensesCreated);
    }
}
