package interface_adapters.individual_expenses;

import app_buisness_rules.individual_expenses.AddIndExpenseInputBoundary;
import app_buisness_rules.individual_expenses.AddIndExpenseInputData;
import java.util.List;
import java.util.UUID;

/** Passes requests for splitting an expense across friends to the use case. */
public class AddIndExpenseController {

  private final AddIndExpenseInputBoundary interactor;

  /**
   * Creates the expense controller.
   *
   * @param interactor the use case that handles the request
   */
  public AddIndExpenseController(AddIndExpenseInputBoundary interactor) {
    this.interactor = interactor;
  }

  /**
   * Submits the expense request.
   *
   * @param otherParticipantIds the users sharing the expense with the payer
   * @param description what the purchase was for
   * @param amount the total purchase amount
   */
  public void execute(
          List<UUID> otherParticipantIds,
          String description,
          double amount) {
    interactor.execute(new AddIndExpenseInputData(
            otherParticipantIds, description, amount));
  }
}
