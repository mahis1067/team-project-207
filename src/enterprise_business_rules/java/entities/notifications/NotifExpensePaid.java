package entities.notifications;

import entities.expenses.ExpenseFactory;
import entities.expenses.ExchangeRatesProvider;
import entities.users.CurrencyType;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Tells a user that another user paid an expense they share. */
public class NotifExpensePaid extends Notification {

  private final String senderUsername;
  private final UUID expenseId;
  private final String expenseName;
  private final double amount;
  private CurrencyType senderCurrency = CurrencyType.USD;

  /**
   * Creates a expense paid notification.
   *
   * @param id             the unique identifier of this notification
   * @param senderId       the user who paid the expense
   * @param receiverId     the user who receives the notification
   * @param read           whether the receiver has read the notification
   * @param createdAt      when the notification was created
   * @param senderUsername the username of the user who paid the expense
   * @param expenseId      the unique identifier of the expense
   * @param expenseName    the description of the expense
   * @param amount         the expense amount
   */
  public NotifExpensePaid(
      UUID id,
      UUID senderId,
      UUID receiverId,
      boolean read,
      Instant createdAt,
      String senderUsername,
      UUID expenseId,
      String expenseName,
      double amount) {
    super(id, senderId, receiverId, read, createdAt);
    this.senderUsername = senderUsername;
    this.expenseId = expenseId;
    this.expenseName = expenseName;
    this.amount = amount;
  }

  public NotifExpensePaid(UUID id, UUID senderId, UUID receiverId, boolean read,
      Instant createdAt, String senderUsername, UUID expenseId, String expenseName,
      double amount, CurrencyType senderCurrency) {
    this(id, senderId, receiverId, read, createdAt, senderUsername, expenseId, expenseName, amount);
    this.senderCurrency = senderCurrency;
  }

  /**
   * Returns the username of the user who paid the expense.
   *
   * @return the sender's username
   */
  public String getSenderUsername() {
    return senderUsername;
  }

  /**
   * Returns the expense's unique identifier.
   *
   * @return the unique identifier of the expense
   */
  public UUID getExpenseId() {
    return expenseId;
  }

  /**
   * Returns the expense description.
   *
   * @return what the expense was for
   */
  public String getExpenseName() {
    return expenseName;
  }

  /**
   * Returns the expense amount.
   *
   * @return the expense amount
   */
  public double getAmount() {
    return amount;
  }

  @Override
  public NotificationType getType() {
    return NotificationType.EXPENSE_PAID;
  }

  @Override
  public String getMessage() {
    return getMessage(CurrencyType.USD);
  }

  @Override
  public String getMessage(CurrencyType currencyType) {
    return String.format(
        "%s paid the expense: %s (%s).",
        senderUsername,
        expenseName,
        currencyType.formatAmount(
            ExpenseFactory.convertAmount(amount, CurrencyType.USD, currencyType)));
  }

  public String getDualCurrencyMessage(CurrencyType recipientCurrency) {
    return getDualCurrencyMessage(
        recipientCurrency,
        new frameworks_and_drivers.currency.ExchangeRateApiClient());
  }

  /**
   * Formats the expense in the sender's and recipient's currencies.
   *
   * @param recipientCurrency the recipient's preferred currency
   * @param ratesProvider the USD-based exchange rates
   * @return the notification message
   */
  public String getDualCurrencyMessage(
      CurrencyType recipientCurrency, ExchangeRatesProvider ratesProvider) {
    String amountText = senderCurrency.formatAmount(
        ExpenseFactory.convertAmount(
            this.amount, CurrencyType.USD, senderCurrency, ratesProvider));
    if (senderCurrency != recipientCurrency) {
      amountText += " / " + recipientCurrency.formatAmount(
          ExpenseFactory.convertAmount(
              this.amount, CurrencyType.USD, recipientCurrency, ratesProvider));
    }
    return String.format(
        "%s paid the expense: %s (%s).", senderUsername, expenseName, amountText);
  }

  /**
   * Returns this USD-based amount using supplied rates for the recipient's currency.
   *
   * @param currencyType the currency to use for display
   * @param ratesProvider current rates based on USD
   * @return the formatted message
   */
  public String getMessage(
      CurrencyType currencyType, ExchangeRatesProvider ratesProvider) {
    double displayAmount =
        ExpenseFactory.convertAmount(amount, CurrencyType.USD, currencyType, ratesProvider);
    return String.format(
        "%s paid the expense: %s (%s).",
        senderUsername, expenseName, currencyType.formatAmount(displayAmount));
  }

  @Override
  public Map<String, Object> getPayload() {
    Map<String, Object> payload = new HashMap<>();
    payload.put(SENDER_USERNAME_KEY, senderUsername);
    payload.put(EXPENSE_ID_KEY, expenseId);
    payload.put(EXPENSE_NAME_KEY, expenseName);
    payload.put(AMOUNT_KEY, amount);
    return payload;
  }
}
