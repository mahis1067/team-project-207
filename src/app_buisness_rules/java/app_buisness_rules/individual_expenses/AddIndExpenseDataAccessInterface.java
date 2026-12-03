package app_buisness_rules.individual_expenses;

import entities.expenses.Expense;
import entities.users.User;
import java.util.List;
import java.util.UUID;

/** Provides the stored information needed for adding a one-to-one expense. */
public interface AddIndExpenseDataAccessInterface {

  /**
   * Looks up an expense participant.
   *
   * @param userId the unique identifier of the user
   * @return the user, or null if the account does not exist
   */
  User findUser(UUID userId);

  /**
   * Saves the one-to-one expenses as a single operation.
   *
   * @param expenses the expenses to save
   */
  void saveExpenses(List<Expense> expenses);
}
