package frameworks_and_drivers.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entities.notifications.NotificationType;
import interface_adapters.load_notifications.NotificationItem;
import interface_adapters.view_manager.ViewManagerModel;
import interface_adapters.view_manager.ViewNames;
import java.awt.Component;
import java.awt.Container;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/** Tests notification presentation binding on the Swing event thread. */
class NotificationBindingTest {

    @Test
    void displaysFriendRequestAndExpenseNotifications()
            throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            NotificationsView view =
                    new NotificationsView(new ViewManagerModel());

            view.showNotifications(List.of(
                    item(NotificationType.NEW_FRIEND_REQUEST,
                            "alice sent a request."),
                    item(NotificationType.NEW_EXPENSE_ADDED,
                            "bob added Dinner ($24.50).")));

            assertEquals(2, view.getPendingCount());
            assertNotNull(find(view, JLabel.class,
                    "alice sent a request."));
            assertNotNull(find(view, JLabel.class,
                    "bob added Dinner ($24.50)."));
            assertNotNull(find(view, JButton.class, "View friends"));
            assertNotNull(find(view, JButton.class, "View expenses"));
        });
    }

    @Test
    void displaysAllInformationalNotificationTypes()
            throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            NotificationsView view =
                    new NotificationsView(new ViewManagerModel());

            view.showNotifications(List.of(
                    item(NotificationType.FRIEND_REQUEST_DENIED,
                            "Request denied."),
                    item(NotificationType.EXPENSE_CONFIRMED,
                            "Expense confirmed."),
                    item(NotificationType.EXPENSE_DENIED,
                            "Expense denied."),
                    item(NotificationType.EXPENSE_PAID,
                            "Expense paid.")));

            assertEquals(0, view.getPendingCount());

            for (String message : List.of(
                    "Request denied.", "Expense confirmed.",
                    "Expense denied.", "Expense paid.")) {
                assertNotNull(find(view, JLabel.class, message));
            }

            assertTrue(find(view, JLabel.class, "Earlier").isVisible());
            assertFalse(find(view, JLabel.class,
                    "You're all caught up.").isVisible());
        });
    }

    @Test
    void repeatedLoadingReplacesOldCards()
            throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            NotificationsView view =
                    new NotificationsView(new ViewManagerModel());

            NotificationItem notification =
                    item(NotificationType.NEW_FRIEND_REQUEST, "First.");

            view.showNotifications(List.of(notification));
            view.showNotifications(List.of(notification));

            assertEquals(1, view.getPendingCount());

            view.showNotifications(List.of(
                    item(NotificationType.NEW_EXPENSE_ADDED, "Second.")));

            assertEquals(1, view.getPendingCount());
            assertNull(find(view, JLabel.class, "First."));
            assertNotNull(find(view, JLabel.class, "Second."));
        });
    }

    @Test
    void loadingAndErrorRemovePreviousData()
            throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            NotificationsView view =
                    new NotificationsView(new ViewManagerModel());

            view.showNotifications(List.of(
                    item(NotificationType.NEW_FRIEND_REQUEST,
                            "Private notification.")));

            view.showLoading();

            assertEquals(0, view.getPendingCount());
            assertNull(find(view, JLabel.class,
                    "Private notification."));
            assertTrue(find(view, JLabel.class,
                    "Loading notifications...").isVisible());

            view.showLoadingError("Failed to load notifications.");

            assertNull(find(view, JLabel.class,
                    "Private notification."));
            assertTrue(find(view, JLabel.class,
                    "Failed to load notifications.").isVisible());
            assertFalse(find(view, JLabel.class,
                    "You're all caught up.").isVisible());
        });
    }

    @Test
    void clearingInboxRemovesPrivateDataAndRestoresEmptyState()
            throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            NotificationsView view =
                    new NotificationsView(new ViewManagerModel());

            view.showNotifications(List.of(
                    item(NotificationType.EXPENSE_PAID, "Old message.")));

            view.clearNotifications();

            assertNull(find(view, JLabel.class, "Old message."));
            assertEquals(0, view.getPendingCount());
            assertFalse(find(view, JLabel.class, "Earlier").isVisible());
            assertTrue(find(view, JLabel.class,
                    "You're all caught up.").isVisible());
        });
    }

    @Test
    void notificationMessagesAreNotInterpretedAsHtml()
            throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            NotificationsView view =
                    new NotificationsView(new ViewManagerModel());

            String message = "<html><b>Untrusted content</b></html>";

            view.showNotifications(List.of(
                    item(NotificationType.EXPENSE_PAID, message)));

            JLabel label = find(view, JLabel.class, message);

            assertNotNull(label);
            assertEquals(Boolean.TRUE,
                    label.getClientProperty("html.disable"));
        });
    }

    @Test
    void friendAndExpenseButtonsNavigateToExistingScreens()
            throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ViewManagerModel navigation = new ViewManagerModel();

            NotificationsView view =
                    new NotificationsView(navigation);

            view.showNotifications(List.of(
                    item(NotificationType.NEW_FRIEND_REQUEST, "Request."),
                    item(NotificationType.NEW_EXPENSE_ADDED, "Expense.")));

            find(view, JButton.class, "View friends").doClick();
            assertEquals(ViewNames.FRIENDS, navigation.getActiveView());

            find(view, JButton.class, "View expenses").doClick();
            assertEquals(ViewNames.EXPENSE, navigation.getActiveView());
        });
    }

    private static NotificationItem item(
            NotificationType type, String message) {
        return new NotificationItem(
                UUID.randomUUID(),
                UUID.randomUUID(),
                type,
                message,
                Instant.parse("2026-11-30T12:00:00Z"));
    }

    private static <T extends Component> T find(
            Component component, Class<T> type, String text) {
        if (type.isInstance(component)) {
            if (component instanceof JLabel label
                    && text.equals(label.getText())) {
                return type.cast(component);
            }

            if (component instanceof JButton button
                    && text.equals(button.getText())) {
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
