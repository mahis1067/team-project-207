package app_business_rules.individual_expenses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import entities.expenses.Expense;
import entities.expenses.ExchangeRatesProvider;
import entities.users.CurrencyType;
import entities.users.User;
import entities.users.UserFactory;
import interface_adapters.session.InMemorySessionState;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests expense validation and conversion without external services. */
class ExpenseCurrencyCoverageTest {

  private final UUID payerId = UUID.randomUUID();
  private final UUID friendId = UUID.randomUUID();
  private final InMemorySessionState session = new InMemorySessionState();
  private final RecordingPresenter presenter = new RecordingPresenter();

  private static final ExchangeRatesProvider RATES =
      () -> Map.of(
          CurrencyType.USD, BigDecimal.ONE,
          CurrencyType.MXN, new BigDecimal("20"));

  @BeforeEach
  void signIn() {
    session.setCurrentUserId(payerId);
  }

  /** Rejects duplicate friend identifiers before accessing persistence. */
  @Test
  void rejectsDuplicateFriends() {
    FakeDataAccess dataAccess = new FakeDataAccess(CurrencyType.USD);

    interactor(dataAccess, RATES).execute(
        new AddIndExpenseInputData(
            List.of(friendId, friendId), "Dinner", 10));

    assertEquals("Choose each friend only once.", presenter.error);
    assertNull(presenter.output);
    assertEquals(0, dataAccess.lookups);
    assertTrue(dataAccess.saved.isEmpty());
  }

  /** Rejects null participant identifiers before accessing persistence. */
  @Test
  void rejectsNullParticipant() {
    FakeDataAccess dataAccess = new FakeDataAccess(CurrencyType.USD);

    interactor(dataAccess, RATES).execute(
        new AddIndExpenseInputData(
            Arrays.asList(friendId, null), "Dinner", 10));

    assertEquals("Choose each friend only once.", presenter.error);
    assertNull(presenter.output);
    assertEquals(0, dataAccess.lookups);
    assertTrue(dataAccess.saved.isEmpty());
  }

  /** Rejects an amount which becomes zero after conversion to USD cents. */
  @Test
  void rejectsShareThatRoundsToZeroUsd() {
    FakeDataAccess dataAccess = new FakeDataAccess(CurrencyType.MXN);

    interactor(dataAccess, RATES).execute(
        new AddIndExpenseInputData(List.of(friendId), "Tea", 0.01));

    assertEquals(
        "The share is too small to represent in USD; increase the amount and try again.",
        presenter.error);
    assertNull(presenter.output);
    assertTrue(dataAccess.saved.isEmpty());
  }

  /** Preserves an actionable API configuration error. */
  @Test
  void reportsMissingExchangeRateConfiguration() {
    FakeDataAccess dataAccess = new FakeDataAccess(CurrencyType.MXN);

    String message =
        "Set the EXCHANGERATE_API_KEY environment variable to convert currencies.";

    interactor(
        dataAccess,
        () -> {
          throw new IllegalStateException(message);
        })
        .execute(new AddIndExpenseInputData(List.of(friendId), "Tea", 20));

    assertEquals(message, presenter.error);
    assertNull(presenter.output);
    assertTrue(dataAccess.saved.isEmpty());
  }

  /** Persists converted USD amounts using deterministic supplied rates. */
  @Test
  void savesConvertedUsdAmount() {
    FakeDataAccess dataAccess = new FakeDataAccess(CurrencyType.MXN);

    interactor(dataAccess, RATES).execute(
        new AddIndExpenseInputData(List.of(friendId), "Dinner", 200));

    assertNull(presenter.error);
    assertEquals(1, dataAccess.saved.size());
    Expense saved = dataAccess.saved.get(0);
    assertEquals(10.00, saved.getAmount());
    assertEquals(payerId, saved.getPayer().getUserId());
    assertEquals(friendId, saved.getParticipants().get(1).getUserId());
    assertEquals("pending", saved.getStatusAll());
    assertEquals(List.of(saved.getExpenseId()), presenter.output.expenseIds());
    assertEquals(200.00, presenter.output.amount());
  }

  /** A missing payer account prevents an expense update. */
  @Test
  void rejectsUpdateForMissingPayerAccount() {
    UpdateIndExpenseDataAccessInterface dataAccess =
        new UpdateIndExpenseDataAccessInterface() {
          @Override
          public User findUser(UUID userId) {
            assertEquals(payerId, userId);
            return null;
          }

          @Override
          public boolean updateExpense(
              UUID expenseId, UUID requesterId, String description, double amount) {
            fail("An expense must not be updated for a missing account.");
            return false;
          }
        };

    String[] error = {null};

    UpdateIndExpenseOutputBoundary output =
        new UpdateIndExpenseOutputBoundary() {
          @Override
          public void prepareSuccessView(UpdateIndExpenseOutputData result) {
            fail("A missing payer account must not produce success.");
          }

          @Override
          public void prepareFailView(String message) {
            error[0] = message;
          }
        };

    new UpdateIndExpenseInteractor(dataAccess, session, output)
        .execute(new UpdateIndExpenseInputData(UUID.randomUUID(), "Tea", 5));

    assertEquals("Your account could not be found.", error[0]);
  }

  private AddIndExpenseInteractor interactor(
      FakeDataAccess dataAccess, ExchangeRatesProvider ratesProvider) {
    return new AddIndExpenseInteractor(
        dataAccess, session, presenter, null, ratesProvider);
  }

  private class FakeDataAccess implements AddIndExpenseDataAccessInterface {

    private final User payer;
    private final User friend;
    private int lookups;
    private List<Expense> saved = List.of();

    FakeDataAccess(CurrencyType currency) {
      payer = UserFactory.create(
          payerId, "payer", "hash", "Test", "Payer", List.of(), currency);
      friend = UserFactory.create(
          friendId, "friend", "hash", "Test", "Friend", List.of());
    }

    @Override
    public User findUser(UUID userId) {
      lookups++;

      if (payerId.equals(userId)) {
        return payer;
      }
      if (friendId.equals(userId)) {
        return friend;
      }
      return null;
    }

    @Override
    public void saveExpenses(List<Expense> expenses) {
      saved = List.copyOf(expenses);
    }
  }

  private static class RecordingPresenter implements AddIndExpenseOutputBoundary {
    private AddIndExpenseOutputData output;
    private String error;

    @Override
    public void prepareSuccessView(AddIndExpenseOutputData result) {
      output = result;
    }

    @Override
    public void prepareFailView(String message) {
      error = message;
    }
  }
}
