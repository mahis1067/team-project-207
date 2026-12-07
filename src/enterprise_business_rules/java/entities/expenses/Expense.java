package entities.expenses;

import entities.users.CurrencyType;
import entities.users.User;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Represents an expense between a certain number of users.
 */
public class Expense {

  private UUID expenseId;
  private String description;
  private double amount;
  private final boolean amountIsOwed;
  private User createdBy;
  private User payer;
  private List<User> participants;
  private LocalDateTime dateCreated;
  private String statusAll;

  /**
   * Creates an expense.
   *
   * @param expenseId    the unique identifier of this expense
   * @param description  the description of what the purchase was
   * @param amount       the total purchase amount
   * @param createdBy    the user who entered the expense
   * @param payer        the user who paid
   * @param participants the users included in the expense
   * @param dateCreated  when the expense was created
   * @param statusAll    the status of the expense (pending, paid, unpaid)
   */
  public Expense(
          UUID expenseId,
          String description,
          double amount,
          User createdBy,
          User payer,
          List<User> participants,
          LocalDateTime dateCreated,
          String statusAll) {

    this(expenseId, description, amount, createdBy, payer, participants, dateCreated,
            statusAll, false);
  }

  /** Creates an expense with either a purchase total or an already calculated share in USD. */
  public Expense(UUID expenseId, String description, double amount, User createdBy, User payer,
                 List<User> participants, LocalDateTime dateCreated, String statusAll,
                 boolean amountIsOwed) {
    this.amountIsOwed = amountIsOwed;
    this.expenseId = expenseId;
    this.description = description;
    this.amount = amount;
    this.createdBy = createdBy;
    this.payer = payer;
    this.participants = new ArrayList<>(participants);
    this.dateCreated = dateCreated;
    this.statusAll = statusAll;
  }

  /**
   * Returns the expense's unique identifier.
   *
   * @return the unique identifier of this expense
   */
  public UUID getExpenseId() {
    return expenseId;
  }

  /**
   * Returns the expense description.
   *
   * @return what the purchase was for
   */
  public String getDescription() {
    return description;
  }

  /**
   * Returns the recorded amount in USD.
   *
   * @return the amount as recorded, either a total or a share
   */
  public double getAmount() {
    return amount;
  }

  /** Returns whether the recorded amount is already the share owed. */
  public boolean isAmountOwed() {
    return amountIsOwed;
  }

  /** Returns the amount owed per participant other than the payer, in USD. */
  public double getAmountOwed() {
    return amountIsOwed || participants.isEmpty() ? amount : amount / participants.size();
  }

  /**
   * Returns this USD-based amount in the selected display currency using supplied rates.
   *
   * @param currency the currency to display
   * @param ratesProvider current rates based on USD
   * @return the converted amount rounded to cents
   */
  public double getAmountInCurrency(
          CurrencyType currency, ExchangeRatesProvider ratesProvider) {
    return ExpenseFactory.convertAmount(amount, CurrencyType.USD, currency, ratesProvider);
  }

  /**
   * Returns the user who created the expense.
   *
   * @return the user who entered the expense
   */
  public User getCreatedBy() {
    return createdBy;
  }

  /**
   * Returns the payer.
   *
   * @return the user who paid
   */
  public User getPayer() {
    return payer;
  }

  /**
   * Returns a list of users related to the expense.
   *
   * @return a copy of the users included in the expense
   */
  public List<User> getParticipants() {
    return new ArrayList<>(participants);
  }

  /**
   * Returns the time the expense was created.
   *
   * @return when the expense record was created
   */
  public LocalDateTime getDateCreated() {
    return dateCreated;
  }

  /**
   * Returns the status of the expense.
   *
   * @return the expense status
   */
  public String getStatusAll() {
    return statusAll;
  }
}
