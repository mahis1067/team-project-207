package app_buisness_rules.view_dashboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entities.expenses.Expense;
import entities.users.User;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ViewDashboardInteractorTest {

    private static final double DELTA = 0.001;

    private final User me = user("Laura");
    private final User jax = user("Jax");
    private final User mahi = user("Mahi");

    @Test
    void noExpensesGivesZeroTotals() {
        FakePresenter presenter = run(List.of());

        assertNull(presenter.error);
        assertEquals(0, presenter.output.youOwe(), DELTA);
        assertEquals(0, presenter.output.owedToYou(), DELTA);
        assertEquals(0, presenter.output.netBalance(), DELTA);
        assertTrue(presenter.output.balances().isEmpty());
        assertTrue(presenter.output.recentExpenses().isEmpty());
    }

    @Test
    void whenIPayFriendOwesHalf() {
        FakePresenter presenter =
                run(List.of(expense("Pizza", 20, me, jax, "pending", 1)));

        assertEquals(10, presenter.output.owedToYou(), DELTA);
        assertEquals(0, presenter.output.youOwe(), DELTA);
        assertEquals(10, presenter.output.netBalance(), DELTA);
        assertEquals(1, presenter.output.balances().size());
        assertEquals("Jax", presenter.output.balances().get(0).name());
        assertEquals(10, presenter.output.balances().get(0).amount(), DELTA);
    }

    @Test
    void whenFriendPaysIOweHalf() {
        FakePresenter presenter =
                run(List.of(expense("Taxi", 30, jax, me, "pending", 1)));

        assertEquals(15, presenter.output.youOwe(), DELTA);
        assertEquals(0, presenter.output.owedToYou(), DELTA);
        assertEquals(-15, presenter.output.netBalance(), DELTA);
        assertEquals(-15, presenter.output.balances().get(0).amount(), DELTA);
    }

    @Test
    void expensesWithSameFriendNetOut() {
        FakePresenter presenter = run(List.of(
                expense("Pizza", 20, me, jax, "pending", 2),
                expense("Coffee", 8, jax, me, "pending", 1)));

        assertEquals(10, presenter.output.owedToYou(), DELTA);
        assertEquals(4, presenter.output.youOwe(), DELTA);
        assertEquals(6, presenter.output.netBalance(), DELTA);
        assertEquals(1, presenter.output.balances().size());
        assertEquals(6, presenter.output.balances().get(0).amount(), DELTA);
    }

    @Test
    void friendWhoIsEvenIsNotListed() {
        FakePresenter presenter = run(List.of(
                expense("Lunch", 10, me, jax, "pending", 2),
                expense("Dinner", 10, jax, me, "pending", 1)));

        assertTrue(presenter.output.balances().isEmpty());
        assertEquals(0, presenter.output.netBalance(), DELTA);
    }

    @Test
    void balancesAreKeptPerFriend() {
        FakePresenter presenter = run(List.of(
                expense("Pizza", 20, me, jax, "pending", 2),
                expense("Movie", 24, mahi, me, "pending", 1)));

        assertEquals(2, presenter.output.balances().size());
        assertEquals(10, presenter.output.owedToYou(), DELTA);
        assertEquals(12, presenter.output.youOwe(), DELTA);
    }

    @Test
    void settledExpensesDoNotCountButStillShowAsRecent() {
        FakePresenter presenter = run(List.of(
                expense("Groceries", 50, me, jax, "paid", 2),
                expense("Tickets", 40, jax, me, "denied", 1)));

        assertEquals(0, presenter.output.youOwe(), DELTA);
        assertEquals(0, presenter.output.owedToYou(), DELTA);
        assertTrue(presenter.output.balances().isEmpty());
        assertEquals(2, presenter.output.recentExpenses().size());
    }

    @Test
    void recentExpensesAreNewestFirstAndLimitedToFive() {
        List<Expense> expenses = new ArrayList<>();
        for (int daysAgo = 7; daysAgo >= 1; daysAgo--) {
            expenses.add(expense("Expense " + daysAgo, 10, me, jax,
                    "pending", daysAgo));
        }

        FakePresenter presenter = run(expenses);

        List<RecentExpense> recent = presenter.output.recentExpenses();
        assertEquals(5, recent.size());
        assertEquals("Expense 1", recent.get(0).description());
        assertEquals("You", recent.get(0).paidBy());
    }

    @Test
    void noUserFails() {
        FakePresenter presenter = new FakePresenter();
        new ViewDashboardInteractor(id -> List.of(), presenter)
                .execute(new ViewDashboardInputData(null));

        assertNotNull(presenter.error);
        assertNull(presenter.output);
    }

    @Test
    void databaseErrorFails() {
        FakePresenter presenter = new FakePresenter();
        ViewDashboardDataAccessInterface brokenDatabase = id -> {
            throw new IllegalStateException("offline");
        };
        new ViewDashboardInteractor(brokenDatabase, presenter)
                .execute(new ViewDashboardInputData(me.getUserId()));

        assertEquals("Unable to load your expenses.", presenter.error);
        assertNull(presenter.output);
    }

    /** Runs the interactor for "me" with the given expenses. */
    private FakePresenter run(List<Expense> expenses) {
        FakePresenter presenter = new FakePresenter();
        new ViewDashboardInteractor(id -> expenses, presenter)
                .execute(new ViewDashboardInputData(me.getUserId()));
        return presenter;
    }

    private static User user(String name) {
        return new User(UUID.randomUUID(), name, null,
                name, "", List.of());
    }

    private static Expense expense(String description, double amount,
                                   User payer, User other, String status,
                                   int daysAgo) {
        return new Expense(UUID.randomUUID(), description, amount, payer,
                payer, List.of(payer, other),
                LocalDateTime.now().minusDays(daysAgo), status);
    }

    /** Remembers whatever the interactor sends it. */
    private static final class FakePresenter
            implements ViewDashboardOutputBoundary {
        private ViewDashboardOutputData output;
        private String error;

        @Override
        public void prepareSuccessView(ViewDashboardOutputData data) {
            output = data;
        }

        @Override
        public void prepareFailView(String message) {
            error = message;
        }
    }
}