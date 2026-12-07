package frameworks_and_drivers.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app_business_rules.logout.LogoutInputData;
import entities.users.CurrencyType;
import interface_adapters.login.LoginViewModel;
import interface_adapters.logout.LogoutController;
import interface_adapters.logout.LogoutViewModel;
import interface_adapters.view_manager.ViewManagerModel;
import interface_adapters.view_dashboard.ViewDashboardController;
import interface_adapters.view_dashboard.ViewDashboardViewModel;
import interface_adapters.view_manager.ViewNames;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

class DashboardViewTest {

    @Test
    void successfulLogoutReturnsToLogin() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            LogoutViewModel logoutModel = new LogoutViewModel();
            ViewManagerModel manager = new ViewManagerModel();
            manager.setActiveView(ViewNames.DASHBOARD);
            new DashboardView(new LoginViewModel(), logoutModel, manager);

            logoutModel.setSuccess(UUID.randomUUID());

            assertEquals(ViewNames.LOGIN, manager.getActiveView());
        });
    }

    @Test
    void failedLogoutStaysOnDashboard() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            LogoutViewModel logoutModel = new LogoutViewModel();
            ViewManagerModel manager = new ViewManagerModel();
            manager.setActiveView(ViewNames.DASHBOARD);
            new DashboardView(new LoginViewModel(), logoutModel, manager);

            logoutModel.setError("No matching active session.");

            assertEquals(ViewNames.DASHBOARD, manager.getActiveView());
        });
    }

    @Test
    void logoutButtonPassesCorrectUserId() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            LoginViewModel loginModel = new LoginViewModel();
            LogoutViewModel logoutModel = new LogoutViewModel();
            ViewManagerModel manager = new ViewManagerModel();
            DashboardView view = new DashboardView(
                    loginModel, logoutModel, manager);

            AtomicReference<LogoutInputData> received =
                    new AtomicReference<>();
            view.setLogoutController(new LogoutController(received::set));

            UUID userId = UUID.randomUUID();
            loginModel.setSuccess(userId, "jane_doe");

            JButton button = findButton(view, "Log out");
            assertNotNull(button);
            button.doClick();

            assertNotNull(received.get());
            assertEquals(userId, received.get().getUserId());
        });
    }

    /**
     * Before any data arrives, both lists show their empty message.
     *
     * @throws Exception if the Swing thread is interrupted
     */
    @Test
    void dashboardShowsEmptyMessagesAtFirst() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            DashboardView view = dataView(new LoginViewModel(),
                    new ViewManagerModel(), new ViewDashboardViewModel(),
                    new ArrayList<>());

            assertTrue(containsLabel(view, "No balances yet."));
            assertTrue(containsLabel(view, "No expenses yet."));
        });
    }

    /**
     * New data in the view model appears in the stat cards and lists.
     *
     * @throws Exception if the Swing thread is interrupted
     */
    @Test
    void dashboardShowsDataFromViewModel() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ViewDashboardViewModel data = new ViewDashboardViewModel();
            DashboardView view = dataView(new LoginViewModel(),
                    new ViewManagerModel(), data, new ArrayList<>());

            data.setDashboard("$4.00", "$10.00", "$6.00",
                    List.of("Jax owes you $6.00"),
                    List.of("Pizza \u00B7 $20.00 \u00B7 paid by You"));

            assertTrue(containsLabel(view, "$4.00"));
            assertTrue(containsLabel(view, "$10.00"));
            assertTrue(containsLabel(view, "$6.00"));
            assertTrue(containsLabel(view, "Jax owes you $6.00"));
            assertTrue(containsLabel(view,
                    "Pizza \u00B7 $20.00 \u00B7 paid by You"));
        });
    }

    /**
     * An error from the use case is shown to the user.
     *
     * @throws Exception if the Swing thread is interrupted
     */
    @Test
    void dashboardShowsErrorMessage() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ViewDashboardViewModel data = new ViewDashboardViewModel();
            DashboardView view = dataView(new LoginViewModel(),
                    new ViewManagerModel(), data, new ArrayList<>());

            data.setError("Unable to load your expenses.");

            assertTrue(containsLabel(view, "Unable to load your expenses."));
        });
    }

    /**
     * Logging in loads the dashboard for that user.
     *
     * @throws Exception if the Swing thread is interrupted
     */
    @Test
    void loginLoadsDashboardForUser() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            LoginViewModel login = new LoginViewModel();
            List<UUID> loads = new ArrayList<>();
            dataView(login, new ViewManagerModel(),
                    new ViewDashboardViewModel(), loads);
            UUID userId = UUID.randomUUID();

            login.setSuccess(userId, "jane_doe");

            assertEquals(List.of(userId), loads);
        });
    }

    /**
     * Coming back to the dashboard (e.g. after adding an expense)
     * loads it again.
     *
     * @throws Exception if the Swing thread is interrupted
     */
    @Test
    void returningToDashboardReloads() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            LoginViewModel login = new LoginViewModel();
            ViewManagerModel navigation = new ViewManagerModel();
            List<UUID> loads = new ArrayList<>();
            dataView(login, navigation, new ViewDashboardViewModel(), loads);
            UUID userId = UUID.randomUUID();
            login.setSuccess(userId, "jane_doe");

            navigation.setActiveView(ViewNames.EXPENSE);
            navigation.setActiveView(ViewNames.DASHBOARD);

            assertEquals(List.of(userId, userId), loads);
        });
    }

    /**
     * Nothing is loaded before anyone logs in.
     *
     * @throws Exception if the Swing thread is interrupted
     */
    @Test
    void dashboardDoesNotLoadBeforeLogin() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ViewManagerModel navigation = new ViewManagerModel();
            List<UUID> loads = new ArrayList<>();
            dataView(new LoginViewModel(), navigation,
                    new ViewDashboardViewModel(), loads);

            navigation.setActiveView(ViewNames.DASHBOARD);

            assertTrue(loads.isEmpty());
        });
    }

    /**
     * Builds a dashboard whose controller only records which user it
     * was asked to load.
     *
     * @param login tells the dashboard who logged in
     * @param navigation switches screens
     * @param data holds the dashboard text
     * @param loads receives every user ID the controller is asked for
     * @return the dashboard
     */
    private static DashboardView dataView(LoginViewModel login,
                                          ViewManagerModel navigation,
                                          ViewDashboardViewModel data,
                                          List<UUID> loads) {
        DashboardView view = new DashboardView(
                login, new LogoutViewModel(), navigation);
        view.setViewDashboard(
                new ViewDashboardController(
                        input -> loads.add(input.userId())),
                data);
        return view;
    }

    @Test
    void logoutWithoutUserDoesNotCallController() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            LoginViewModel loginModel = new LoginViewModel();
            LogoutViewModel logoutModel = new LogoutViewModel();
            ViewManagerModel manager = new ViewManagerModel();
            DashboardView view = new DashboardView(
                    loginModel, logoutModel, manager);

            AtomicInteger calls = new AtomicInteger();
            view.setLogoutController(new LogoutController(
                    data -> calls.incrementAndGet()));

            JButton button = findButton(view, "Log out");
            assertNotNull(button);
            button.doClick();

            assertEquals(0, calls.get());
        });
    }

    @Test
    void logoutAfterSuccessDoesNotCallControllerAgain() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            LoginViewModel loginModel = new LoginViewModel();
            LogoutViewModel logoutModel = new LogoutViewModel();
            ViewManagerModel manager = new ViewManagerModel();
            DashboardView view = new DashboardView(
                    loginModel, logoutModel, manager);

            AtomicInteger calls = new AtomicInteger();
            view.setLogoutController(new LogoutController(
                    data -> calls.incrementAndGet()));

            UUID userId = UUID.randomUUID();
            loginModel.setSuccess(userId, "jane_doe");

            JButton button = findButton(view, "Log out");
            assertNotNull(button);
            button.doClick();
            assertEquals(1, calls.get());

            logoutModel.setSuccess(userId);
            assertEquals(ViewNames.LOGIN, manager.getActiveView());

            button.doClick();
            assertEquals(1, calls.get());
        });
    }

    @Test
    void loginUpdatesWelcomeMessage() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            LoginViewModel loginModel = new LoginViewModel();
            DashboardView view = new DashboardView(
                    loginModel,
                    new LogoutViewModel(),
                    new ViewManagerModel());

            loginModel.setSuccess(
                    UUID.randomUUID(), "jane_doe", "Jane Doe", CurrencyType.USD);

            assertTrue(containsLabel(view, "Welcome back, Jane Doe!"));
        });
    }

    @Test
    void loginUpdatesBalanceCurrency() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            LoginViewModel loginModel = new LoginViewModel();
            DashboardView view = new DashboardView(
                    loginModel,
                    new LogoutViewModel(),
                    new ViewManagerModel());

            loginModel.setSuccess(UUID.randomUUID(), "jane_doe", CurrencyType.MXN);

            assertTrue(containsLabel(view, CurrencyType.MXN.formatAmount(0)));
        });
    }

    @Test
    void addExpenseButtonRequestsAddExpenseForm() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ViewManagerModel manager = new ViewManagerModel();
            manager.setActiveView(ViewNames.DASHBOARD);
            DashboardView view = new DashboardView(
                    new LoginViewModel(),
                    new LogoutViewModel(),
                    manager);

            AtomicInteger requests = new AtomicInteger();
            manager.addPropertyChangeListener(event -> {
                if (ViewManagerModel.ADD_EXPENSE_REQUESTED.equals(
                        event.getPropertyName())) {
                    requests.incrementAndGet();
                }
            });

            JButton button = findButton(view, "+ Add expense");
            assertNotNull(button);
            button.doClick();

            assertEquals(1, requests.get());
            assertEquals(ViewNames.DASHBOARD, manager.getActiveView());
        });
    }

    @Test
    void failedLogoutPreservesUserSession() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            LoginViewModel loginModel = new LoginViewModel();
            LogoutViewModel logoutModel = new LogoutViewModel();
            ViewManagerModel manager = new ViewManagerModel();
            manager.setActiveView(ViewNames.DASHBOARD);
            DashboardView view = new DashboardView(
                    loginModel, logoutModel, manager);

            AtomicInteger calls = new AtomicInteger();
            AtomicReference<LogoutInputData> received =
                    new AtomicReference<>();
            view.setLogoutController(new LogoutController(data -> {
                calls.incrementAndGet();
                received.set(data);
            }));

            UUID userId = UUID.randomUUID();
            loginModel.setSuccess(userId, "jane_doe");

            JButton button = findButton(view, "Log out");
            assertNotNull(button);
            button.doClick();
            assertEquals(1, calls.get());

            logoutModel.setError("No matching active session.");
            assertEquals(ViewNames.DASHBOARD, manager.getActiveView());

            button.doClick();
            assertEquals(2, calls.get());
            assertNotNull(received.get());
            assertEquals(userId, received.get().getUserId());
        });
    }

    private static JButton findButton(
            final Component component, final String text) {
        if (component instanceof JButton button
                && text.equals(button.getText())) {
            return button;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JButton result = findButton(child, text);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    private static boolean containsLabel(
            final Component component, final String text) {
        if (component instanceof JLabel label
                && text.equals(label.getText())) {
            return true;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                if (containsLabel(child, text)) {
                    return true;
                }
            }
        }
        return false;
    }
}
