package app_business_rules.view_dashboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entities.expenses.Expense;
import entities.users.CurrencyType;
import entities.users.User;
import entities.users.UserFactory;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Tests dashboard payment filtering and exceptional expense records. */
class DashboardCoverageTest {

  private final User me = user("Alice", CurrencyType.CAD);
  private final User friend = user("Bob", CurrencyType.USD);
  private final User stranger = user("Charlie", CurrencyType.MXN);

  /** An empty participant list must not affect financial totals. */
  @Test
  void emptyParticipantsDoNotAffectBalances() {
    Expense empty = expense(
        "Empty expense", 25, friend, List.of(), "pending", 1);

    ViewDashboardOutputData result = run(List.of(empty));

    assertEquals(0.0, result.youOwe());
    assertEquals(0.0, result.owedToYou());
    assertEquals(0.0, result.netBalance());
    assertTrue(result.balances().isEmpty());
    assertTrue(result.expensesToPay().isEmpty());
  }

  /** Confirmed incoming expenses expose the payer and both currencies. */
  @Test
  void confirmedIncomingExpensesAppearInPaymentList() {
    Expense confirmed = expense(
        "Confirmed expense", 40, friend, List.of(friend, me),
        "confirmed", 1);

    ViewDashboardOutputData result = run(List.of(confirmed));

    assertEquals(20.0, result.youOwe());
    assertEquals(1, result.expensesToPay().size());

    RecentExpense payment = result.expensesToPay().get(0);

    assertEquals("Confirmed expense", payment.description());
    assertEquals("Bob", payment.paidBy());
    assertEquals(40.0, payment.amount());
    assertEquals(confirmed.getDateCreated(), payment.date());
    assertEquals(CurrencyType.USD, payment.payerCurrency());
    assertEquals(CurrencyType.CAD, payment.otherCurrency());
  }

  /** Payment lists exclude own, unrelated, pending and settled expenses. */
  @Test
  void paymentListExcludesIneligibleExpenses() {
    List<Expense> expenses = List.of(
        expense("Payable", 20, friend, List.of(friend, me), "confirmed", 1),
        expense("Own expense", 30, me, List.of(me, friend), "confirmed", 2),
        expense("Unrelated", 40, friend, List.of(friend, stranger), "confirmed", 3),
        expense("Pending", 50, friend, List.of(friend, me), "pending", 4),
        expense("Paid", 60, friend, List.of(friend, me), "paid", 5),
        expense("Denied", 70, friend, List.of(friend, me), "denied", 6));

    ViewDashboardOutputData result = run(expenses);

    assertEquals(1, result.expensesToPay().size());
    assertEquals("Payable", result.expensesToPay().get(0).description());
    assertEquals(35.0, result.youOwe());
    assertEquals(15.0, result.owedToYou());
    assertEquals(-20.0, result.netBalance());
    assertEquals(1, result.expensesCreated().size());
    assertEquals("Own expense", result.expensesCreated().get(0).description());
  }

  /** Payable expenses are ordered from newest to oldest. */
  @Test
  void payableExpensesAreSortedByDate() {
    Expense older = expense(
        "Older", 20, friend, List.of(friend, me), "confirmed", 3);
    Expense newer = expense(
        "Newer", 30, friend, List.of(friend, me), "confirmed", 1);

    ViewDashboardOutputData result = run(List.of(older, newer));

    assertEquals(
        List.of("Newer", "Older"),
        result.expensesToPay().stream().map(RecentExpense::description).toList());
  }

  private ViewDashboardOutputData run(List<Expense> expenses) {
    RecordingPresenter presenter = new RecordingPresenter();

    new ViewDashboardInteractor(id -> expenses, presenter)
        .execute(new ViewDashboardInputData(me.getUserId()));

    assertNull(presenter.error);
    assertNotNull(presenter.output);
    return presenter.output;
  }

  private static User user(String name, CurrencyType currency) {
    return UserFactory.create(
        UUID.randomUUID(), name, "hash", name, "", List.of(), currency);
  }

  private static Expense expense(
      String description, double amount, User payer,
      List<User> participants, String status, int daysAgo) {
    return new Expense(
        UUID.randomUUID(), description, amount, payer, payer, participants,
        LocalDateTime.of(2026, 12, 1, 12, 0).minusDays(daysAgo), status);
  }

  private static class RecordingPresenter implements ViewDashboardOutputBoundary {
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
