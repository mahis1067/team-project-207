package frameworks_and_drivers.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapters.view_manager.ViewManagerModel;
import interface_adapters.view_manager.ViewNames;
import entities.users.CurrencyType;
import java.awt.Component;
import java.awt.Container;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link NotificationsView}: the empty state, the pending count,
 * the "Earlier" section, and which screen each button opens.
 */
class NotificationsViewTest {

    /**
     * A new page has no pending notifications and shows the
     * "You're all caught up." message.
     *
     * @throws Exception if the Swing thread is interrupted
     */
    @Test
    void emptyPageShowsCaughtUpMessage() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            NotificationsView view =
                    new NotificationsView(new ViewManagerModel());

            assertEquals(0, view.getPendingCount());
            JLabel empty = findLabel(view, "You're all caught up.");
            assertNotNull(empty);
            assertTrue(empty.isVisible());
        });
    }

    /**
     * Adding a notification hides the "You're all caught up." message.
     *
     * @throws Exception if the Swing thread is interrupted
     */
    @Test
    void addingNotificationHidesCaughtUpMessage() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            NotificationsView view =
                    new NotificationsView(new ViewManagerModel());

            view.addFriendRequest("Yuntian");

            assertFalse(findLabel(view, "You're all caught up.").isVisible());
        });
    }

    /**
     * Clicking Accept on a friend request opens the Friends screen.
     *
     * @throws Exception if the Swing thread is interrupted
     */
    @Test
    void acceptFriendRequestOpensFriends() throws Exception {
        assertButtonOpens(true, "Accept", ViewNames.FRIENDS);
    }

    /**
     * Clicking Deny on a friend request opens the Friends screen.
     *
     * @throws Exception if the Swing thread is interrupted
     */
    @Test
    void denyFriendRequestOpensFriends() throws Exception {
        assertButtonOpens(true, "Deny", ViewNames.FRIENDS);
    }

    /**
     * Clicking Confirm on an expense opens the Expense screen.
     *
     * @throws Exception if the Swing thread is interrupted
     */
    @Test
    void confirmExpenseOpensExpense() throws Exception {
        assertButtonOpens(false, "Confirm", ViewNames.EXPENSE);
    }

    /**
     * Clicking Deny on an expense opens the Expense screen.
     *
     * @throws Exception if the Swing thread is interrupted
     */
    @Test
    void denyExpenseOpensExpense() throws Exception {
        assertButtonOpens(false, "Deny", ViewNames.EXPENSE);
    }

    /**
     * Only friend requests and expenses count as pending; notifications
     * under "Earlier" do not.
     *
     * @throws Exception if the Swing thread is interrupted
     */
    @Test
    void pendingCountIgnoresEarlierNotifications() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            NotificationsView view =
                    new NotificationsView(new ViewManagerModel());

            view.addExpense("Mahi", "Pizza night", "12.50");
            view.addFriendRequest("Yuntian");
            view.addEarlier("Jax", "confirmed your expense.", true);

            assertEquals(2, view.getPendingCount());
        });
    }

    @Test
    void expenseShareUsesSelectedCurrencyAndCode() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            NotificationsView view = new NotificationsView(new ViewManagerModel());

            view.addExpense("Mahi", "Pizza night", "12.50", CurrencyType.MXN);

            assertTrue(containsLabelText(view, "MXN"));
            assertFalse(containsLabelText(view, "$12.50 USD"));
        });
    }

    /**
     * The "Earlier" heading is hidden until an earlier notification is
     * added.
     *
     * @throws Exception if the Swing thread is interrupted
     */
    @Test
    void earlierHeadingAppearsOnlyAfterEarlierNotification()
            throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            NotificationsView view =
                    new NotificationsView(new ViewManagerModel());
            JLabel heading = findLabel(view, "Earlier");

            assertFalse(heading.isVisible());
            view.addEarlier("Mahi", "denied your expense.", false);
            assertTrue(heading.isVisible());
        });
    }

    /**
     * Adds one friend request or expense, clicks a button on it and
     * checks which screen opens.
     *
     * @param friendRequest true to add a friend request, false for an
     *                      expense
     * @param buttonText the text of the button to click
     * @param expectedView the screen that should open
     * @throws Exception if the Swing thread is interrupted
     */
    private static void assertButtonOpens(boolean friendRequest,
                                          String buttonText,
                                          String expectedView)
            throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ViewManagerModel navigation = new ViewManagerModel();
            navigation.setActiveView(ViewNames.NOTIFICATIONS);
            NotificationsView view = new NotificationsView(navigation);
            if (friendRequest) {
                view.addFriendRequest("Yuntian");
            } else {
                view.addExpense("Mahi", "Pizza night", "12.50");
            }

            JButton button = findButton(view, buttonText);
            assertNotNull(button);
            button.doClick();

            assertEquals(expectedView, navigation.getActiveView());
        });
    }

    /**
     * Searches a component and everything inside it for a button.
     *
     * @param component where to start searching
     * @param text the button's text
     * @return the button, or null if there is none
     */
    private static JButton findButton(Component component, String text) {
        if (component instanceof JButton button
                && text.equals(button.getText())) {
            return button;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JButton found = findButton(child, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * Searches a component and everything inside it for a label.
     *
     * @param component where to start searching
     * @param text the label's text
     * @return the label, or null if there is none
     */
    private static JLabel findLabel(Component component, String text) {
        if (component instanceof JLabel label
                && text.equals(label.getText())) {
            return label;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JLabel found = findLabel(child, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static boolean containsLabelText(Component component, String text) {
        if (component instanceof JLabel label && label.getText().contains(text)) {
            return true;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                if (containsLabelText(child, text)) {
                    return true;
                }
            }
        }
        return false;
    }
}