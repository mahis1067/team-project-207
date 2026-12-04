package interface_adapters.load_notifications;

import app_business_rules.load_notifications.LoadNotificationsOutputBoundary;
import app_business_rules.load_notifications.LoadNotificationsOutputData;
import entities.notifications.Notification;
import entities.notifications.NotifNewExpenseAdded;
import entities.notifications.NotifExpensePaid;
import entities.users.CurrencyType;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/** Converts notification entities into presentation data. */
public final class LoadNotificationsPresenter implements LoadNotificationsOutputBoundary {

  private final LoadNotificationsViewModel viewModel;
  private final Supplier<CurrencyType> currencySupplier;

  /**
   * Creates the notification loading presenter.
   *
   * @param viewModel the notification presentation model
   */
  public LoadNotificationsPresenter(LoadNotificationsViewModel viewModel) {
    this(viewModel, () -> CurrencyType.USD);
  }

  /**
   * Creates the notification loading presenter with a source for the recipient's currency.
   *
   * @param viewModel the notification presentation model
   * @param currencySupplier provides the recipient's preferred currency
   */
  public LoadNotificationsPresenter(
      LoadNotificationsViewModel viewModel, Supplier<CurrencyType> currencySupplier) {
    this.viewModel = Objects.requireNonNull(viewModel);
    this.currencySupplier = Objects.requireNonNull(currencySupplier);
  }

  @Override
  public void prepareSuccessView(LoadNotificationsOutputData outputData) {
    List<NotificationItem> items = new ArrayList<>();

    for (Notification notification : outputData.getNotifications()) {
      var currency = Objects.requireNonNull(currencySupplier.get(), "display currency");
      String message = notification.getMessage(currency);
      if (notification instanceof NotifNewExpenseAdded expense) {
        message = expense.getDualCurrencyMessage(currency);
        items.add(new NotificationItem(
            notification.getId(), notification.getSenderId(), notification.getType(),
            message, notification.getCreatedAt(), expense.getExpenseId(),
            expense.getExpenseName(), expense.getAmount(), expense.getSenderCurrency(),
            expense.getExpenseStatus()));
      } else if (notification instanceof NotifExpensePaid expense) {
        items.add(new NotificationItem(
            notification.getId(), notification.getSenderId(), notification.getType(),
            expense.getDualCurrencyMessage(currency), notification.getCreatedAt()));
      } else {
        items.add(new NotificationItem(
            notification.getId(), notification.getSenderId(), notification.getType(),
            message, notification.getCreatedAt()));
      }
    }

    viewModel.setSuccess(outputData.getReceiverId(), items);
  }

  @Override
  public void prepareFailView(String errorMessage) {
    viewModel.setError(errorMessage);
  }
}
