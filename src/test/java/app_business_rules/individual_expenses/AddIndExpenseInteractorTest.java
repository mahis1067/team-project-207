package app_buisness_rules.individual_expenses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entities.expenses.Expense;
import entities.users.User;
import interface_adapters.individual_expenses.AddIndExpenseController;
import interface_adapters.individual_expenses.AddIndExpensePresenter;
import interface_adapters.individual_expenses.AddIndExpenseViewModel;
import interface_adapters.session.InMemorySessionState;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the add expense use case through its controller and presenter. */
class AddIndExpenseInteractorTest {

  private final InMemorySessionState session = new InMemorySessionState();

  private final User payer =
          new User(UUID.randomUUID(), "payer", "hash", "Test", "Payer", new ArrayList<>());
  private final User other =
          new User(UUID.randomUUID(), "other", "hash", "Test", "Other", new ArrayList<>());
  private final User secondOther =
          new User(UUID.randomUUID(), "second", "hash", "Test", "Second", new ArrayList<>());
  private final User thirdOther =
          new User(UUID.randomUUID(), "third", "hash", "Test", "Third", new ArrayList<>());
  private Expense savedExpense;
  private List<Expense> savedExpenses = List.of();

  private final AddIndExpenseViewModel viewModel = new AddIndExpenseViewModel();
  private AddIndExpenseController controller;

  /** Signs in the payer before each request. */
  @BeforeEach
  void signInPayer() {
    session.setCurrentUserId(payer.getUserId());
    TestExpenseDataAccess dataAccess = new TestExpenseDataAccess();
    AddIndExpensePresenter presenter = new AddIndExpensePresenter(viewModel);
    AddIndExpenseInteractor interactor =
            new AddIndExpenseInteractor(dataAccess, session, presenter);
    controller = new AddIndExpenseController(interactor);
  }

  /** Tests valid expense request goe the view. */
  @Test
  void validRequestUpdatesViewModel() {
    controller.execute(List.of(other.getUserId()), " Groceries ", 10.10);

    assertEquals(2, savedExpense.getParticipants().size());
    assertEquals(payer, savedExpense.getParticipants().get(0));
    assertEquals(other, savedExpense.getParticipants().get(1));
    assertEquals(payer, savedExpense.getPayer());
    assertEquals(payer, savedExpense.getCreatedBy());
    assertEquals("pending", savedExpense.getStatusAll());
    assertNotNull(savedExpense.getDateCreated());
    assertEquals(List.of(savedExpense.getExpenseId()), viewModel.getState().expenseIds());
    assertEquals("Groceries", viewModel.getState().description());
    assertEquals(10.10, viewModel.getState().amount());
    assertNull(viewModel.getState().errorMessage());
  }

  /** Divides cents between friends only and saves one pairwise expense per friend. */
  @Test
  void splitsAmountEvenlyAcrossSelectedFriends() {
    controller.execute(
        List.of(other.getUserId(), secondOther.getUserId(), thirdOther.getUserId()),
        "Dinner",
        10.00);

    assertEquals(3, savedExpenses.size());
    assertEquals(3.34, savedExpenses.get(0).getAmount());
    assertEquals(3.33, savedExpenses.get(1).getAmount());
    assertEquals(3.33, savedExpenses.get(2).getAmount());
    assertEquals(
        10.00,
        savedExpenses.stream().mapToDouble(Expense::getAmount).sum(),
        0.000001);
    assertEquals(3, viewModel.getState().expenseIds().size());
    assertEquals(2, savedExpenses.get(0).getParticipants().size());
  }

  /** Rejects a split that would produce zero-cent expenses. */
  @Test
  void rejectsAmountTooSmallForSelectedFriends() {
    controller.execute(List.of(other.getUserId(), secondOther.getUserId()), "Tea", 0.01);

    assertTrue(savedExpenses.isEmpty());
    assertNotNull(viewModel.getState().errorMessage());
  }

  /** Tests that the same user cannot occupy both places in an expense. */
  @Test
  void rejectsRepeatedParticipant() {
    controller.execute(List.of(payer.getUserId()), "Tea", 3);
    assertNull(savedExpense);
    assertNotNull(viewModel.getState().errorMessage());
  }

  /** Tests that both participants must have accounts. */
  @Test
  void rejectsUnknownAccounts() {
    session.setCurrentUserId(UUID.randomUUID());
    controller.execute(List.of(other.getUserId()), "Tea", 3);
    assertNull(savedExpense);
    assertNotNull(viewModel.getState().errorMessage());

    session.setCurrentUserId(payer.getUserId());
    controller.execute(List.of(UUID.randomUUID()), "Tea", 3);
    assertNull(savedExpense);
    assertNotNull(viewModel.getState().errorMessage());
  }

  /** Rejects zero. */
  @Test
  void rejectsZero() {
    controller.execute(List.of(other.getUserId()), "Tea", 0);
    assertNull(savedExpense);
    assertNotNull(viewModel.getState().errorMessage());
  }

  /** Rejects a negative total. */
  @Test
  void rejectsNegative() {
    controller.execute(List.of(other.getUserId()), "Tea", -1);
    assertNull(savedExpense);
    assertNotNull(viewModel.getState().errorMessage());
  }

  /** Rejects a fraction of a cent. */
  @Test
  void rejectsFractionalCent() {
    controller.execute(List.of(other.getUserId()), "Tea", 0.001);
    assertNull(savedExpense);
    assertNotNull(viewModel.getState().errorMessage());
  }

  /** Rejects a price above the maximum. */
  @Test
  void rejectsAboveLimit() {
    controller.execute(List.of(other.getUserId()), "Tea", 10_000_000_000.00);
    assertNull(savedExpense);
    assertNotNull(viewModel.getState().errorMessage());
  }

  /** Tests that an expense needs a purchase description. */
  @Test
  void rejectsBlankDescription() {
    controller.execute(List.of(other.getUserId()), " ", 3);
    assertNull(savedExpense);
    assertNotNull(viewModel.getState().errorMessage());
  }

  /** Tests that a signed-out user cannot change expenses. */
  @Test
  void rejectsSignedOutUser() {
    session.clear();
    controller.execute(List.of(other.getUserId()), "Tea", 3);
    assertNull(savedExpense);
    assertEquals("Sign in to manage your expenses.", viewModel.getState().errorMessage());
  }

  /** Stores the expense test results in memory. */
  private class TestExpenseDataAccess implements AddIndExpenseDataAccessInterface {
    @Override
    public User findUser(UUID id) {
      if (payer.getUserId().equals(id)) {
        return payer;
      }
      if (other.getUserId().equals(id)) {
        return other;
      }
      if (secondOther.getUserId().equals(id)) {
        return secondOther;
      }
      if (thirdOther.getUserId().equals(id)) {
        return thirdOther;
      }
      return null;
    }

    @Override
    public void saveExpenses(List<Expense> expenses) {
      savedExpenses = List.copyOf(expenses);
      savedExpense = savedExpenses.get(0);
    }
  }
}
