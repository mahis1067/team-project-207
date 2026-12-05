package frameworks_and_drivers.view;

import entities.users.CurrencyType;
import interface_adapters.login.LoginViewModel;
import interface_adapters.logout.LogoutController;
import interface_adapters.logout.LogoutViewModel;
import interface_adapters.view_dashboard.ViewDashboardController;
import interface_adapters.view_dashboard.ViewDashboardViewModel;
import interface_adapters.view_manager.ViewManagerModel;
import interface_adapters.view_manager.ViewNames;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.UUID;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Home screen shown after logging in. */
public class DashboardView extends JPanel implements PropertyChangeListener {

    /** Number of stat cards across the top. */
    private static final int STAT_COLUMNS = 3;
    /** Shown in the stat cards before anything is loaded. */
    private static final String ZERO = CurrencyType.USD.formatAmount(0);
    /** Shown when there are no balances. */
    private static final String NO_BALANCES = "No balances yet.";
    /** Shown when there are no expenses. */
    private static final String NO_EXPENSES = "No expenses yet.";

    /** Tells the dashboard who logged in. */
    private final LoginViewModel loginViewModel;
    /** Tells the dashboard when logout succeeds. */
    private final LogoutViewModel logoutViewModel;
    /** Used to switch screens. */
    private final ViewManagerModel viewManagerModel;
    /** Runs the logout use case; set by AppBuilder. */
    private LogoutController logoutController;
    /** Runs the view dashboard use case; set by AppBuilder. */
    private ViewDashboardController viewDashboardController;
    /** Holds the dashboard text; set by AppBuilder. */
    private ViewDashboardViewModel viewDashboardViewModel;
    /** ID of the logged-in user. */
    private UUID currentUserId;
    private CurrencyType currentCurrency = CurrencyType.USD;

    /** Greets the logged-in user. */
    private final JLabel welcomeLabel =
            Theme.label("Welcome back!", Theme.TITLE, Theme.TEXT);
    /** Total the user owes. */
    private final JLabel youOweLabel =
            Theme.label(ZERO, Theme.STAT, Theme.RED);
    /** Total owed to the user. */
    private final JLabel owedToYouLabel =
            Theme.label(ZERO, Theme.STAT, Theme.GREEN);
    /** Owed to the user minus what they owe. */
    private final JLabel netBalanceLabel =
            Theme.label(ZERO, Theme.STAT, Theme.TEXT);
    /** One line per friend balance. */
    private final JPanel balancesList = verticalList();
    /** One line per recent expense. */
    private final JPanel recentList = verticalList();

    /**
     * Builds the dashboard.
     *
     * @param loginViewModel tells the dashboard who logged in
     * @param logoutViewModel tells the dashboard when logout succeeds
     * @param viewManagerModel the model used to switch screens
     */
    public DashboardView(LoginViewModel loginViewModel,
                         LogoutViewModel logoutViewModel,
                         ViewManagerModel viewManagerModel) {
        this.loginViewModel = loginViewModel;
        this.logoutViewModel = logoutViewModel;
        this.viewManagerModel = viewManagerModel;
        loginViewModel.addPropertyChangeListener(this);
        logoutViewModel.addPropertyChangeListener(this);
        viewManagerModel.addPropertyChangeListener(this);

        setLayout(new BorderLayout());
        setBackground(Theme.BACKGROUND);
        add(new NavigationBar(viewManagerModel, ViewNames.DASHBOARD),
                BorderLayout.WEST);

        fillList(balancesList, List.of(), NO_BALANCES);
        fillList(recentList, List.of(), NO_EXPENSES);

        JPanel content = new JPanel(new BorderLayout(0, Theme.PAD));
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(
                Theme.PAD, Theme.PAD, Theme.PAD, Theme.PAD));
        content.add(buildTop(), BorderLayout.NORTH);
        content.add(buildLists(), BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);
    }

    /**
     * Sets the logout controller.
     *
     * @param logoutController the logout controller
     */
    public void setLogoutController(LogoutController logoutController) {
        this.logoutController = logoutController;
    }

    /**
     * Connects the view dashboard use case.
     *
     * @param controller loads the dashboard
     * @param viewModel holds the dashboard text
     */
    public void setViewDashboard(ViewDashboardController controller,
                                 ViewDashboardViewModel viewModel) {
        this.viewDashboardController = controller;
        this.viewDashboardViewModel = viewModel;
        viewModel.addPropertyChangeListener(this);
    }

    /**
     * Updates the screen after login, logout, a screen change, or when
     * the dashboard data changes.
     *
     * @param evt the change event
     */
    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        Object source = evt.getSource();
        if (source == loginViewModel && loginViewModel.isSuccessful()) {
            currentUserId = loginViewModel.getUserId();
            currentCurrency = loginViewModel.getCurrencyType();
            if (viewDashboardViewModel != null) {
                viewDashboardViewModel.setCurrencyType(currentCurrency);
            }
            welcomeLabel.setText(
                    "Welcome back, " + loginViewModel.getFullName() + "!");
            updateCurrencyAmounts();
            loadDashboard();
        } else if (source == logoutViewModel
                && logoutViewModel.isSuccessful()) {
            currentUserId = null;
            currentCurrency = CurrencyType.USD;
            updateCurrencyAmounts();
            viewManagerModel.setActiveView(ViewNames.LOGIN);
        } else if (source == viewManagerModel
                && ViewNames.DASHBOARD.equals(evt.getNewValue())) {
            loadDashboard();
        } else if (source == viewDashboardViewModel) {
            showDashboard();
        }
    }

    private void loadDashboard() {
        if (viewDashboardController != null && currentUserId != null) {
            viewDashboardController.execute(currentUserId);
        }
    }

    private void showDashboard() {
        if (viewDashboardViewModel.getError() != null) {
            fillList(balancesList, List.of(),
                    viewDashboardViewModel.getError());
            return;
        }
        youOweLabel.setText(viewDashboardViewModel.getYouOwe());
        owedToYouLabel.setText(viewDashboardViewModel.getOwedToYou());
        netBalanceLabel.setText(viewDashboardViewModel.getNetBalance());
        fillList(balancesList, viewDashboardViewModel.getBalances(),
                NO_BALANCES);
        fillList(recentList, viewDashboardViewModel.getRecentExpenses(),
                NO_EXPENSES);
    }

    private JPanel buildTop() {
        JButton addExpenseButton = Theme.primaryButton("+ Add expense");
        JButton logoutButton = Theme.secondaryButton("Log out");
        addExpenseButton.addActionListener(e -> viewManagerModel.requestAddExpense());
        logoutButton.addActionListener(e -> logOut());

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.add(addExpenseButton);
        buttons.add(logoutButton);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(welcomeLabel, BorderLayout.WEST);
        header.add(buttons, BorderLayout.EAST);

        JPanel stats =
                new JPanel(new GridLayout(1, STAT_COLUMNS, Theme.PAD, 0));
        stats.setOpaque(false);
        stats.add(statCard("You owe", youOweLabel));
        stats.add(statCard("Owed to you", owedToYouLabel));
        stats.add(statCard("Net balance", netBalanceLabel));

        JPanel top = new JPanel(new BorderLayout(0, Theme.PAD));
        top.setOpaque(false);
        top.add(header, BorderLayout.NORTH);
        top.add(stats, BorderLayout.CENTER);
        return top;
    }

    private JPanel buildLists() {
        JPanel lists = new JPanel(new GridLayout(1, 2, Theme.PAD, 0));
        lists.setOpaque(false);
        lists.add(listCard("Who owes who", balancesList));
        lists.add(listCard("Recent expenses", recentList));
        return lists;
    }

    private void logOut() {
        if (logoutController != null && currentUserId != null) {
            logoutController.execute(currentUserId);
        }
    }

    private void updateCurrencyAmounts() {
        String zeroAmount = currentCurrency.formatAmount(0);
        youOweLabel.setText(zeroAmount);
        owedToYouLabel.setText(zeroAmount);
        netBalanceLabel.setText(zeroAmount);
    }

    private static JPanel statCard(String title, JLabel amount) {
        JPanel card = Theme.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(Theme.label(title, Theme.SMALL, Theme.MUTED));
        card.add(amount);
        return card;
    }

    private JPanel listCard(String title, JPanel list) {
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(list, BorderLayout.NORTH);

        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(0, Theme.GAP));
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        heading.add(Theme.label(title, Theme.HEADING, Theme.TEXT), BorderLayout.WEST);
        if (list == recentList) {
            JButton seeAll = new JButton("See all");
            seeAll.setBorderPainted(false);
            seeAll.setForeground(Theme.BLUE);
            seeAll.addActionListener(
                    event -> viewManagerModel.setActiveView(ViewNames.EXPENSE));
            heading.add(seeAll, BorderLayout.EAST);
        }
        card.add(heading, BorderLayout.NORTH);
        card.add(holder, BorderLayout.CENTER);
        return card;
    }

    private static JPanel verticalList() {
        JPanel list = new JPanel();
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setOpaque(false);
        return list;
    }

    private static void fillList(JPanel list, List<String> lines,
                                 String emptyText) {
        list.removeAll();
        if (lines.isEmpty()) {
            list.add(Theme.label(emptyText, Theme.BODY, Theme.MUTED));
        } else {
            for (String line : lines) {
                JLabel row = Theme.label(line, Theme.BODY, Theme.TEXT);
                row.setBorder(
                        BorderFactory.createEmptyBorder(0, 0, Theme.GAP, 0));
                list.add(row);
            }
        }
        list.revalidate();
        list.repaint();
    }
}
