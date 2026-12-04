package app_business_rules.individual_expenses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.fail;

import interface_adapters.individual_expenses.RemoveIndExpensePresenter;
import interface_adapters.individual_expenses.RemoveIndExpenseViewModel;
import interface_adapters.individual_expenses.UpdateIndExpensePresenter;
import interface_adapters.individual_expenses.UpdateIndExpenseViewModel;
import interface_adapters.session.InMemorySessionState;
import entities.users.User;
import entities.users.UserFactory;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests validation and persistence failures for expense modification. */
class ExpenseFailurePathsTest {

  private final InMemorySessionState session = new InMemorySessionState();
  private final UUID expenseId = UUID.randomUUID();

  /** Establishes an authenticated session. */
  @BeforeEach
  void signIn() {
    session.setCurrentUserId(UUID.randomUUID());
  }

  /** Rejects a missing remove request without accessing persistence. */
  @Test
  void removeRejectsNullInput() {
    assertRemoveValidationFailure(null);
  }

  /** Rejects a remove request without an expense identifier. */
  @Test
  void removeRejectsNullExpenseId() {
    assertRemoveValidationFailure(new RemoveIndExpenseInputData(null));
  }

  /** Reports a controlled failure when expense removal fails. */
  @Test
  void removeHandlesPersistenceFailure() {
    RemoveIndExpenseViewModel viewModel = new RemoveIndExpenseViewModel();

    RemoveIndExpenseDataAccessInterface dataAccess =
        (id, requester) -> {
          throw new IllegalStateException("Simulated database failure.");
        };

    RemoveIndExpenseInteractor interactor =
        new RemoveIndExpenseInteractor(
            dataAccess, session, new RemoveIndExpensePresenter(viewModel));

    interactor.execute(new RemoveIndExpenseInputData(expenseId));

    assertNull(viewModel.getState().expenseId());
    assertEquals(
        "Unable to remove the expense.", viewModel.getState().errorMessage());
  }

  /** Rejects a missing update request without accessing persistence. */
  @Test
  void updateRejectsNullInput() {
    assertUpdateValidationFailure(null);
  }

  /** Rejects an update request without an expense identifier. */
  @Test
  void updateRejectsNullExpenseId() {
    assertUpdateValidationFailure(
        new UpdateIndExpenseInputData(null, "Tea", 3.00));
  }

  /** Reports a controlled failure when expense updating fails. */
  @Test
  void updateHandlesPersistenceFailure() {
    UpdateIndExpenseViewModel viewModel = new UpdateIndExpenseViewModel();

    UpdateIndExpenseDataAccessInterface dataAccess =
        new UpdateIndExpenseDataAccessInterface() {
          @Override
          public User findUser(UUID userId) {
            return UserFactory.create(userId, "payer", "", "", "", java.util.List.of());
          }

          @Override
          public boolean updateExpense(
              UUID id, UUID requester, String description, double amount) {
            throw new IllegalStateException("Simulated database failure.");
          }
        };

    UpdateIndExpenseInteractor interactor =
        new UpdateIndExpenseInteractor(
            dataAccess, session, new UpdateIndExpensePresenter(viewModel));

    interactor.execute(new UpdateIndExpenseInputData(expenseId, "Tea", 3.00));

    assertNull(viewModel.getState().expenseId());
    assertEquals(
        "Unable to update the expense.", viewModel.getState().errorMessage());
  }

  private void assertRemoveValidationFailure(RemoveIndExpenseInputData input) {
    RemoveIndExpenseViewModel viewModel = new RemoveIndExpenseViewModel();

    RemoveIndExpenseDataAccessInterface dataAccess =
        (id, requester) -> fail("Invalid input must not access persistence.");

    RemoveIndExpenseInteractor interactor =
        new RemoveIndExpenseInteractor(
            dataAccess, session, new RemoveIndExpensePresenter(viewModel));

    interactor.execute(input);

    assertNull(viewModel.getState().expenseId());
    assertEquals(
        "An expense ID is required.", viewModel.getState().errorMessage());
  }

  private void assertUpdateValidationFailure(UpdateIndExpenseInputData input) {
    UpdateIndExpenseViewModel viewModel = new UpdateIndExpenseViewModel();

    UpdateIndExpenseDataAccessInterface dataAccess =
        new UpdateIndExpenseDataAccessInterface() {
          @Override
          public User findUser(UUID userId) {
            return UserFactory.create(userId, "payer", "", "", "", java.util.List.of());
          }

          @Override
          public boolean updateExpense(
              UUID id, UUID requester, String description, double amount) {
            throw new AssertionError("Invalid input must not access persistence.");
          }
        };

    UpdateIndExpenseInteractor interactor =
        new UpdateIndExpenseInteractor(
            dataAccess, session, new UpdateIndExpensePresenter(viewModel));

    interactor.execute(input);

    assertNull(viewModel.getState().expenseId());
    assertEquals(
        "An expense ID is required.", viewModel.getState().errorMessage());
  }
}
