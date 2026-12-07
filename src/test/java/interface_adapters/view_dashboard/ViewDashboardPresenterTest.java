package interface_adapters.view_dashboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import app_business_rules.view_dashboard.FriendBalance;
import app_business_rules.view_dashboard.RecentExpense;
import app_business_rules.view_dashboard.ViewDashboardOutputData;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link ViewDashboardPresenter}: how numbers are turned into
 * the text shown on the dashboard.
 */
class ViewDashboardPresenterTest {

    /** Separator used between parts of a recent expense line. */
    private static final String DOT = " \u00B7 ";

    /** The view model the presenter writes into. */
    private final ViewDashboardViewModel viewModel =
            new ViewDashboardViewModel();
    /** The presenter under test. */
    private final ViewDashboardPresenter presenter =
            new ViewDashboardPresenter(viewModel);

    /** Totals are shown as dollars with two decimals. */
    @Test
    void formatsTotalsAsDollars() {
        presenter.prepareSuccessView(output(4, 10, 6, List.of(), List.of()));

        assertEquals("$4.00 USD", viewModel.getYouOwe());
        assertEquals("$10.00 USD", viewModel.getOwedToYou());
        assertEquals("$6.00 USD", viewModel.getNetBalance());
    }

    /** A negative net balance is shown with a minus sign before the $. */
    @Test
    void negativeNetBalanceHasMinusSign() {
        presenter.prepareSuccessView(output(10, 6, -4, List.of(), List.of()));

        assertEquals("-$4.00 USD", viewModel.getNetBalance());
    }

    /** A positive friend balance means the friend owes the user. */
    @Test
    void positiveBalanceSaysFriendOwesYou() {
        presenter.prepareSuccessView(output(0, 6, 6,
                List.of(new FriendBalance("Jax", 6)), List.of()));

        assertEquals(List.of("Jax owes you $6.00 USD"), viewModel.getBalances());
    }

    /** A negative friend balance means the user owes the friend. */
    @Test
    void negativeBalanceSaysYouOweFriend() {
        presenter.prepareSuccessView(output(12, 0, -12,
                List.of(new FriendBalance("Mahi", -12)), List.of()));

        assertEquals(List.of("You owe Mahi $12.00 USD"), viewModel.getBalances());
    }

    /** A recent expense shows description, amount, payer and date. */
    @Test
    void recentExpenseLineHasAllDetails() {
        RecentExpense pizza = new RecentExpense("Pizza", "You", 20,
                LocalDateTime.of(2026, 11, 28, 12, 0));
        presenter.prepareSuccessView(output(0, 10, 10,
                List.of(), List.of(pizza)));

        assertEquals(
                List.of("Pizza" + DOT + "$20.00 USD" + DOT + "paid by You"
                        + DOT + "28/11/26"),
                viewModel.getRecentExpenses());
    }

    /** A recent expense without a date leaves the date out. */
    @Test
    void recentExpenseWithoutDateSkipsDate() {
        RecentExpense taxi = new RecentExpense("Taxi", "Jax", 30, null);
        presenter.prepareSuccessView(output(15, 0, -15,
                List.of(), List.of(taxi)));

        assertEquals(List.of("Taxi" + DOT + "$30.00 USD" + DOT + "paid by Jax"),
                viewModel.getRecentExpenses());
    }

    /** A failure stores the error message in the view model. */
    @Test
    void failureStoresError() {
        presenter.prepareFailView("Unable to load your expenses.");

        assertEquals("Unable to load your expenses.", viewModel.getError());
    }

    /** A success after a failure clears the old error. */
    @Test
    void successClearsPreviousError() {
        presenter.prepareFailView("Unable to load your expenses.");
        presenter.prepareSuccessView(output(0, 0, 0, List.of(), List.of()));

        assertNull(viewModel.getError());
    }

    /** The view model tells its listeners when new data arrives. */
    @Test
    void successNotifiesListeners() {
        int[] calls = {0};
        viewModel.addPropertyChangeListener(event -> calls[0]++);

        presenter.prepareSuccessView(output(0, 0, 0, List.of(), List.of()));

        assertEquals(1, calls[0]);
    }

    /**
     * Builds output data for a test.
     *
     * @param youOwe total the user owes
     * @param owedToYou total owed to the user
     * @param net the net balance
     * @param balances the friend balances
     * @param recent the recent expenses
     * @return the output data
     */
    private static ViewDashboardOutputData output(double youOwe,
                                                  double owedToYou,
                                                  double net,
                                                  List<FriendBalance> balances,
                                                  List<RecentExpense> recent) {
        return new ViewDashboardOutputData(youOwe, owedToYou, net,
                balances, recent);
    }
}