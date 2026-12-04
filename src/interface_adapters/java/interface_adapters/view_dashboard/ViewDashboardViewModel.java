package interface_adapters.view_dashboard;

import app_business_rules.view_dashboard.RecentExpense;
import entities.users.CurrencyType;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import java.util.Objects;

/** Holds the dashboard text, ready to show on screen. */
public class ViewDashboardViewModel {

    /** Property name fired whenever the state changes. */
    public static final String STATE = "state";
    /** Shown before anything is loaded. */
    private static final String ZERO = "$0.00";

    /** Notifies listeners when the state changes. */
    private final PropertyChangeSupport support =
            new PropertyChangeSupport(this);

    /** Total the user owes, e.g. "$12.50". */
    private String youOwe = ZERO;
    /** Total owed to the user. */
    private String owedToYou = ZERO;
    /** Owed to the user minus what they owe. */
    private String netBalance = ZERO;
    /** One line per friend, e.g. "Jax owes you $6.00". */
    private List<String> balances = List.of();
    /** One line per recent expense. */
    private List<String> recentExpenses = List.of();
    /** One line per confirmed expense the user owes. */
    private List<String> expensesToPay = List.of();
    /** Expenses created by the user that are still active. */
    private List<RecentExpense> expensesCreated = List.of();
    /** The last error, or null if loading worked. */
    private String error;
    private CurrencyType currencyType = CurrencyType.USD;

    /**
     * Stores a successfully loaded dashboard and notifies listeners.
     *
     * @param youOwe total the user owes
     * @param owedToYou total owed to the user
     * @param netBalance owed to the user minus what they owe
     * @param balances one line per friend
     * @param recentExpenses one line per recent expense
     */
    public void setDashboard(String youOwe, String owedToYou,
                             String netBalance, List<String> balances,
                             List<String> recentExpenses) {
        setDashboard(youOwe, owedToYou, netBalance, balances, recentExpenses, List.of());
    }

    public void setDashboard(String youOwe, String owedToYou,
                             String netBalance, List<String> balances,
                             List<String> recentExpenses, List<String> expensesToPay) {
        setDashboard(youOwe, owedToYou, netBalance, balances, recentExpenses,
                expensesToPay, List.of());
    }

    public void setDashboard(String youOwe, String owedToYou,
                             String netBalance, List<String> balances,
                             List<String> recentExpenses, List<String> expensesToPay,
                             List<RecentExpense> expensesCreated) {
        this.youOwe = youOwe;
        this.owedToYou = owedToYou;
        this.netBalance = netBalance;
        this.balances = List.copyOf(balances);
        this.recentExpenses = List.copyOf(recentExpenses);
        this.expensesToPay = List.copyOf(expensesToPay);
        this.expensesCreated = List.copyOf(expensesCreated);
        this.error = null;
        support.firePropertyChange(STATE, null, this);
    }

    /**
     * Stores an error and notifies listeners.
     *
     * @param error the message to show
     */
    public void setError(String error) {
        this.error = error;
        support.firePropertyChange(STATE, null, this);
    }

    /**
     * Returns the total the user owes.
     *
     * @return e.g. "$12.50"
     */
    public String getYouOwe() {
        return youOwe;
    }

    /**
     * Returns the total owed to the user.
     *
     * @return e.g. "$12.50"
     */
    public String getOwedToYou() {
        return owedToYou;
    }

    /**
     * Returns the net balance.
     *
     * @return e.g. "-$4.00"
     */
    public String getNetBalance() {
        return netBalance;
    }

    /**
     * Returns one line per friend.
     *
     * @return the "who owes who" lines
     */
    public List<String> getBalances() {
        return balances;
    }

    /**
     * Returns one line per recent expense.
     *
     * @return the recent expense lines
     */
    public List<String> getRecentExpenses() {
        return recentExpenses;
    }

    public List<String> getExpensesToPay() { return expensesToPay; }

    public List<RecentExpense> getExpensesCreated() { return expensesCreated; }

    public CurrencyType getCurrencyType() { return currencyType; }

    public void setCurrencyType(CurrencyType value) {
        this.currencyType = Objects.requireNonNull(value);
    }

    /**
     * Returns the last error.
     *
     * @return the error, or null if loading worked
     */
    public String getError() {
        return error;
    }

    /**
     * Registers a listener for state changes.
     *
     * @param listener the listener to add
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }
}
