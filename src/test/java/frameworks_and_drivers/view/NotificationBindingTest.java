package frameworks_and_drivers.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app_business_rules.friend_requests.AcceptFriendRequestInputData;
import app_business_rules.friend_requests.DenyFriendRequestInputData;
import entities.notifications.NotificationType;
import entities.users.CurrencyType;
import interface_adapters.friend_requests.AcceptFriendRequestController;
import interface_adapters.friend_requests.AcceptFriendRequestViewModel;
import interface_adapters.friend_requests.DenyFriendRequestController;
import interface_adapters.friend_requests.DenyFriendRequestViewModel;
import interface_adapters.load_notifications.NotificationItem;
import interface_adapters.view_manager.ViewManagerModel;
import interface_adapters.view_manager.ViewNames;
import java.awt.Component;
import java.awt.Container;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/** Tests notification presentation binding on the Swing event thread. */
class NotificationBindingTest {

  @Test
  void displaysFriendRequestAndExpenseNotifications() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          NotificationsView view = new NotificationsView(new ViewManagerModel());

          view.showNotifications(
              List.of(
                  item(NotificationType.NEW_FRIEND_REQUEST, "alice sent a request."),
                  item(NotificationType.NEW_EXPENSE_ADDED, "bob added Dinner ($24.50).")));

          assertEquals(2, view.getPendingCount());
          assertNotNull(find(view, JLabel.class, "alice sent a request."));
          assertNotNull(find(view, JLabel.class, "bob added Dinner ($24.50)."));
          assertNotNull(find(view, JButton.class, "Accept"));
          assertNotNull(find(view, JButton.class, "Confirm"));
          assertEquals(2, countButtons(view, "Deny"));
        });
  }

  @Test
  void displaysAllInformationalNotificationTypes() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          NotificationsView view = new NotificationsView(new ViewManagerModel());

          view.showNotifications(
              List.of(
                  item(NotificationType.FRIEND_REQUEST_DENIED, "Request denied."),
                  item(NotificationType.EXPENSE_CONFIRMED, "Expense confirmed."),
                  item(NotificationType.EXPENSE_DENIED, "Expense denied."),
                  item(NotificationType.EXPENSE_PAID, "Expense paid.")));

          assertEquals(0, view.getPendingCount());

          for (String message :
              List.of(
                  "Request denied.", "Expense confirmed.",
                  "Expense denied.", "Expense paid.")) {
            assertNotNull(find(view, JLabel.class, message));
          }

          assertTrue(find(view, JLabel.class, "Earlier").isVisible());
          assertFalse(find(view, JLabel.class, "You're all caught up.").isVisible());
        });
  }

  @Test
  void repeatedLoadingReplacesOldCards() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          NotificationsView view = new NotificationsView(new ViewManagerModel());

          NotificationItem notification = item(NotificationType.NEW_FRIEND_REQUEST, "First.");

          view.showNotifications(List.of(notification));
          view.showNotifications(List.of(notification));

          assertEquals(1, view.getPendingCount());

          view.showNotifications(List.of(item(NotificationType.NEW_EXPENSE_ADDED, "Second.")));

          assertEquals(1, view.getPendingCount());
          assertNull(find(view, JLabel.class, "First."));
          assertNotNull(find(view, JLabel.class, "Second."));
        });
  }

  @Test
  void loadingAndErrorRemovePreviousData() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          NotificationsView view = new NotificationsView(new ViewManagerModel());

          view.showNotifications(
              List.of(item(NotificationType.NEW_FRIEND_REQUEST, "Private notification.")));

          view.showLoading();

          assertEquals(0, view.getPendingCount());
          assertNull(find(view, JLabel.class, "Private notification."));
          assertTrue(find(view, JLabel.class, "Loading notifications...").isVisible());

          view.showLoadingError("Failed to load notifications.");

          assertNull(find(view, JLabel.class, "Private notification."));
          assertTrue(find(view, JLabel.class, "Failed to load notifications.").isVisible());
          assertFalse(find(view, JLabel.class, "You're all caught up.").isVisible());
        });
  }

  @Test
  void clearingInboxRemovesPrivateDataAndRestoresEmptyState() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          NotificationsView view = new NotificationsView(new ViewManagerModel());

          view.showNotifications(List.of(item(NotificationType.EXPENSE_PAID, "Old message.")));

          view.clearNotifications();

          assertNull(find(view, JLabel.class, "Old message."));
          assertEquals(0, view.getPendingCount());
          assertFalse(find(view, JLabel.class, "Earlier").isVisible());
          assertTrue(find(view, JLabel.class, "You're all caught up.").isVisible());
        });
  }

  @Test
  void notificationMessagesAreNotInterpretedAsHtml() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          NotificationsView view = new NotificationsView(new ViewManagerModel());

          String message = "<html><b>Untrusted content</b></html>";

          view.showNotifications(List.of(item(NotificationType.EXPENSE_PAID, message)));

          JLabel label = find(view, JLabel.class, message);

          assertNotNull(label);
          assertEquals(Boolean.TRUE, label.getClientProperty("html.disable"));

          for (NotificationType type : List.of(
              NotificationType.NEW_FRIEND_REQUEST,
              NotificationType.NEW_EXPENSE_ADDED)) {
            view.showNotifications(List.of(item(type, message)));

            JLabel actionLabel = find(view, JLabel.class, message);
            assertNotNull(actionLabel);
            assertEquals(
                Boolean.TRUE, actionLabel.getClientProperty("html.disable"));
          }
        });
  }

  @Test
  void friendRequestButtonsInvokeControllers() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          ViewManagerModel navigation = new ViewManagerModel();
          navigation.setActiveView(ViewNames.NOTIFICATIONS);
          NotificationsView view = new NotificationsView(navigation);
          UUID receiverId = UUID.randomUUID();

          NotificationItem request =
              item(NotificationType.NEW_FRIEND_REQUEST, "Request.");

          AtomicReference<AcceptFriendRequestInputData> accepted =
              new AtomicReference<>();
          AtomicReference<DenyFriendRequestInputData> denied =
              new AtomicReference<>();
          AtomicInteger refreshes = new AtomicInteger();

          view.setCurrentUserIdSupplier(() -> receiverId);
          view.setRefreshAction(refreshes::incrementAndGet);
          view.setFriendRequestActions(
              new AcceptFriendRequestController(accepted::set),
              new AcceptFriendRequestViewModel(),
              new DenyFriendRequestController(denied::set),
              new DenyFriendRequestViewModel());

          view.showNotifications(List.of(request));

          JButton accept = find(view, JButton.class, "Accept");
          assertNotNull(accept);
          accept.doClick();

          assertEquals(
              new AcceptFriendRequestInputData(
                  request.id(), request.senderId(), receiverId),
              accepted.get());
          assertNull(denied.get());
          assertEquals(1, refreshes.get());

          JButton deny = find(view, JButton.class, "Deny");
          assertNotNull(deny);
          deny.doClick();

          assertEquals(
              new DenyFriendRequestInputData(
                  request.id(), receiverId, request.senderId()),
              denied.get());
          assertEquals(2, refreshes.get());
          assertEquals(ViewNames.NOTIFICATIONS, navigation.getActiveView());
        });
  }

  @Test
  void expenseButtonsInvokeConfiguredActions() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          ViewManagerModel navigation = new ViewManagerModel();
          navigation.setActiveView(ViewNames.NOTIFICATIONS);
          NotificationsView view = new NotificationsView(navigation);
          UUID receiverId = UUID.randomUUID();

          NotificationItem pending = new NotificationItem(
              UUID.randomUUID(), UUID.randomUUID(),
              NotificationType.NEW_EXPENSE_ADDED,
              "Expense.", Instant.parse("2026-11-30T12:00:00Z"),
              UUID.randomUUID(), "Dinner", 24.50,
              CurrencyType.USD, "pending");

          AtomicReference<NotificationItem> confirmed = new AtomicReference<>();
          AtomicReference<NotificationItem> denied = new AtomicReference<>();
          AtomicReference<NotificationItem> paid = new AtomicReference<>();
          AtomicInteger refreshes = new AtomicInteger();

          view.setCurrentUserIdSupplier(() -> receiverId);
          view.setRefreshAction(refreshes::incrementAndGet);
          view.setExpenseActions(
              (item, userId) -> {
                assertEquals(receiverId, userId);
                confirmed.set(item);
              },
              (item, userId) -> {
                assertEquals(receiverId, userId);
                denied.set(item);
              },
              (item, userId) -> {
                assertEquals(receiverId, userId);
                paid.set(item);
              });

          view.showNotifications(List.of(pending));

          JButton confirm = find(view, JButton.class, "Confirm");
          assertNotNull(confirm);
          confirm.doClick();
          assertEquals(pending, confirmed.get());

          JButton deny = find(view, JButton.class, "Deny");
          assertNotNull(deny);
          deny.doClick();
          assertEquals(pending, denied.get());

          NotificationItem payable = new NotificationItem(
              pending.id(), pending.senderId(), pending.type(),
              pending.message(), pending.createdAt(),
              pending.expenseId(), pending.expenseName(),
              pending.amount(), pending.senderCurrency(), "confirmed");

          view.showNotifications(List.of(payable));

          JButton markPaid = find(view, JButton.class, "Mark paid");
          assertNotNull(markPaid);
          markPaid.doClick();

          assertEquals(payable, paid.get());
          assertEquals(3, refreshes.get());
          assertEquals(ViewNames.NOTIFICATIONS, navigation.getActiveView());
        });
  }

  private static int countButtons(Component component, String text) {
    int count = 0;

    if (component instanceof JButton button && text.equals(button.getText())) {
      count++;
    }

    if (component instanceof Container container) {
      for (Component child : container.getComponents()) {
        count += countButtons(child, text);
      }
    }

    return count;
  }

  private static NotificationItem item(NotificationType type, String message) {
    return new NotificationItem(
        UUID.randomUUID(), UUID.randomUUID(), type, message, Instant.parse("2026-11-30T12:00:00Z"));
  }

  private static <T extends Component> T find(Component component, Class<T> type, String text) {
    if (type.isInstance(component)) {
      if (component instanceof JLabel label && text.equals(label.getText())) {
        return type.cast(component);
      }

      if (component instanceof JButton button && text.equals(button.getText())) {
        return type.cast(component);
      }
    }

    if (component instanceof Container container) {
      for (Component child : container.getComponents()) {
        T found = find(child, type, text);

        if (found != null) {
          return found;
        }
      }
    }

    return null;
  }
}
