package app_business_rules.individual_expenses;

import app_business_rules.notifications.NotificationEventGateway;
import app_business_rules.logout.SessionState;
import entities.expenses.Expense;
import entities.expenses.ExpenseDetails;
import entities.expenses.ExpenseFactory;
import entities.expenses.ExchangeRatesProvider;
import frameworks_and_drivers.currency.ExchangeRateApiClient;
import entities.users.User;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Handles splitting an expense across one-to-one expenses. */
public class AddIndExpenseInteractor implements AddIndExpenseInputBoundary {

  private static final double MAX_AMOUNT = 9_999_999_999.99;

  private final SessionState session;
  private final AddIndExpenseDataAccessInterface dataAccess;
  private final AddIndExpenseOutputBoundary presenter;
  private final NotificationEventGateway notifications;
  private final ExchangeRatesProvider ratesProvider;

  /**
   * Creates the expense interactor.
   *
   * @param dataAccess access to stored expense information
   * @param session the current login session
   * @param presenter receives the result of the request
   */
  public AddIndExpenseInteractor(
      AddIndExpenseDataAccessInterface dataAccess,
      SessionState session,
      AddIndExpenseOutputBoundary presenter) {
    this(dataAccess, session, presenter, null);
  }

  /**
   * Creates the expense interactor with notification publishing.
   *
   * @param dataAccess access to stored expense information
   * @param session the current login session
   * @param presenter receives the result of the request
   * @param notifications notification event gateway
   */
  public AddIndExpenseInteractor(
      AddIndExpenseDataAccessInterface dataAccess,
      SessionState session,
      AddIndExpenseOutputBoundary presenter,
      NotificationEventGateway notifications) {
    this(dataAccess, session, presenter, notifications, new ExchangeRateApiClient());
  }

  /**
   * Creates the interactor with a supplied exchange-rate provider.
   *
   * @param dataAccess expense persistence
   * @param session current session
   * @param presenter output boundary
   * @param notifications notification gateway
   * @param ratesProvider USD-based exchange rates
   */
  public AddIndExpenseInteractor(
      AddIndExpenseDataAccessInterface dataAccess,
      SessionState session,
      AddIndExpenseOutputBoundary presenter,
      NotificationEventGateway notifications,
      ExchangeRatesProvider ratesProvider) {
    this.dataAccess = dataAccess;
    this.session = session;
    this.presenter = presenter;
    this.notifications = notifications;
    this.ratesProvider = java.util.Objects.requireNonNull(ratesProvider);
  }

  @Override
  public void execute(AddIndExpenseInputData input) {
    UUID payerId = session.getCurrentUserId();
    if (payerId == null) {
      presenter.prepareFailView("Sign in to manage your expenses.");
      return;
    }
    if (input == null
        || input.otherParticipantIds() == null
        || input.otherParticipantIds().isEmpty()) {
      presenter.prepareFailView("Choose at least one friend.");
      return;
    }
    List<UUID> otherParticipantIds = input.otherParticipantIds();
    Set<UUID> uniqueParticipantIds = new HashSet<>();
    for (UUID otherParticipantId : otherParticipantIds) {
      if (otherParticipantId == null || !uniqueParticipantIds.add(otherParticipantId)) {
        presenter.prepareFailView("Choose each friend only once.");
        return;
      }
      if (payerId.equals(otherParticipantId)) {
        presenter.prepareFailView("Choose friends other than yourself.");
        return;
      }
    }
    if (input.description() == null || input.description().isBlank()) {
      presenter.prepareFailView("Enter a description.");
      return;
    }
    double amount = input.amount();
    boolean withinRange = amount > 0 && amount <= MAX_AMOUNT;
    // Rounding to the nearest cent must leave the original price unchanged.
    double roundedAmount = Math.round(amount * 100) / 100.0;
    if (!withinRange || amount != roundedAmount) {
      presenter.prepareFailView("Enter a positive amount within the limit, in whole cents.");
      return;
    }
    long totalCents = BigDecimal.valueOf(amount).movePointRight(2).longValueExact();
    long centsPerFriend = totalCents / otherParticipantIds.size();
    long remainingCents = totalCents % otherParticipantIds.size();
    if (centsPerFriend == 0) {
      presenter.prepareFailView("The amount is too small to split among the selected friends.");
      return;
    }

    String description = input.description().strip();
    List<Expense> expenses = new ArrayList<>();
    try {
      User payer = dataAccess.findUser(payerId);
      if (payer == null) {
        presenter.prepareFailView("Both participants must have an account.");
        return;
      }
      LocalDateTime dateCreated = LocalDateTime.now(ZoneOffset.UTC);
      for (int i = 0; i < otherParticipantIds.size(); i++) {
        User otherParticipant = dataAccess.findUser(otherParticipantIds.get(i));
        if (otherParticipant == null) {
          presenter.prepareFailView("Both participants must have an account.");
          return;
        }
        long shareCents = centsPerFriend + (i < remainingCents ? 1 : 0);
        double shareAmount = BigDecimal.valueOf(shareCents, 2).doubleValue();
        Expense expense =
            ExpenseFactory.create(
                new ExpenseDetails(
                    UUID.randomUUID(),
                    description,
                    shareAmount,
                    payer,
                    payer,
                    List.of(payer, otherParticipant),
                    dateCreated,
                      "pending"),
                  ratesProvider);
        if (expense.getAmount() <= 0) {
          presenter.prepareFailView(
              "The share is too small to represent in USD; increase the amount and try again.");
          return;
        }
        expenses.add(expense);
      }
      dataAccess.saveExpenses(expenses);
    } catch (IllegalStateException exception) {
      java.util.logging.Logger.getLogger(AddIndExpenseInteractor.class.getName())
          .log(java.util.logging.Level.SEVERE, "Expense creation failed.", exception);
      String errorMessage = exception.getMessage();
      presenter.prepareFailView(
          errorMessage != null && errorMessage.contains("EXCHANGERATE_API_KEY")
              ? errorMessage
              : "Unable to save the expense.");
      return;
    }
    if (notifications != null) {
      for (Expense expense : expenses) {
        try {
          notifications.expenseAdded(expense);
        } catch (RuntimeException notificationFailure) {
          // Expense was saved; notification delivery is best-effort.
          java.util.logging.Logger.getLogger(AddIndExpenseInteractor.class.getName())
              .log(
                  java.util.logging.Level.WARNING,
                  "Expense saved, but notification publishing failed.",
                  notificationFailure);
        }
      }
    }
    presenter.prepareSuccessView(
        new AddIndExpenseOutputData(
            expenses.stream().map(Expense::getExpenseId).toList(), description, amount));
  }
}
