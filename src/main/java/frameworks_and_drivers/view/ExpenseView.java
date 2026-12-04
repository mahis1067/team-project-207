package frameworks_and_drivers.view;

import app_buisness_rules.view_dashboard.RecentExpense;
import entities.expenses.ExpenseFactory;
import entities.users.CurrencyType;
import interface_adapters.individual_expenses.AddIndExpenseController;
import interface_adapters.individual_expenses.AddIndExpenseViewModel;
import interface_adapters.individual_expenses.RemoveIndExpenseController;
import interface_adapters.individual_expenses.RemoveIndExpenseViewModel;
import interface_adapters.load_friends.LoadFriendsController;
import interface_adapters.load_friends.LoadFriendsViewModel;
import interface_adapters.view_dashboard.ViewDashboardController;
import interface_adapters.view_dashboard.ViewDashboardViewModel;
import interface_adapters.view_manager.ViewManagerModel;
import interface_adapters.view_manager.ViewNames;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

/** Screen for recording a shared expense. */
public class ExpenseView extends JPanel {

    private static final String EXPENSES_PAGE = "expenses";
    private static final String ADD_EXPENSE_PAGE = "add-expense";

    /** Categories the user can pick from. */
    private static final String[] CATEGORIES = {
            "Food", "Transport", "Rent & bills", "Fun", "Other",
    };
    /** Used to switch screens. */
    private final ViewManagerModel viewManagerModel;
    private final NavigationBar navigationBar;
    /** Holds the result of adding an expense. */
    private final AddIndExpenseViewModel addExpenseViewModel;
    /** Holds the user's friends once they are loaded. */
    private final LoadFriendsViewModel loadFriendsViewModel;
    private final CardLayout pageLayout = new CardLayout();
    private final JPanel pages = new JPanel(pageLayout);
    private final JPanel expensesToPayList = new JPanel();
    private final JPanel expensesMadeList = new JPanel();
    /** What the expense was for. */
    private final JTextField descriptionField = Theme.textField();
    /** Total amount paid. */
    private final JTextField amountField = Theme.textField();
    /** Who paid. */
    private final JComboBox<String> paidByBox =
            styledBox(new String[] {"You"});
    /** The expense category. */
    private final JComboBox<String> categoryBox = styledBox(CATEGORIES);
    /** Friends sharing the expense with the payer. */
    private final DefaultListModel<String> friendListModel = new DefaultListModel<>();
    private final JList<String> splitWithList = new JList<>(friendListModel) {
        @Override
        protected void processMouseEvent(MouseEvent event) {
            if (event.getID() == MouseEvent.MOUSE_PRESSED) {
                requestFocusInWindow();
                int index = locationToIndex(event.getPoint());
                if (index >= 0 && getCellBounds(index, index).contains(event.getPoint())) {
                    if (isSelectedIndex(index)) removeSelectionInterval(index, index);
                    else addSelectionInterval(index, index);
                }
                return;
            }
            super.processMouseEvent(event);
        }
    };
    /** Shows feedback after a button is clicked. */
    private final JLabel statusLabel =
            Theme.label(" ", Theme.SMALL, Theme.MUTED);
    /** The IDs of the friends shown. */
    private List<UUID> friendIds = new ArrayList<>();
    /** Sends new expenses to the add expense use case. */
    private AddIndExpenseController addExpenseController;
    private RemoveIndExpenseController removeExpenseController;
    private RemoveIndExpenseViewModel removeExpenseViewModel;
    private List<UUID> replacingExpenseIds = List.of();
    /** Asks the load friends use case for the users friends. */
    private LoadFriendsController loadFriendsController;
    private ViewDashboardController viewDashboardController;
    private ViewDashboardViewModel viewDashboardViewModel;
    private Supplier<UUID> currentUserIdSupplier = () -> null;

    /**
     * Builds the add expense screen.
     *
     * @param viewManagerModel the model used to switch screens
     * @param addExpenseViewModel the result of adding an expense
     * @param loadFriendsViewModel the friends of the logged-in user
     */
    public ExpenseView(ViewManagerModel viewManagerModel,
                       AddIndExpenseViewModel addExpenseViewModel,
                       LoadFriendsViewModel loadFriendsViewModel) {
        this.viewManagerModel = viewManagerModel;
        this.addExpenseViewModel = addExpenseViewModel;
        this.loadFriendsViewModel = loadFriendsViewModel;
        splitWithList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        splitWithList.setCellRenderer(
                (list, value, index, selected, focused) -> new JCheckBox(value, selected));
        splitWithList.setVisibleRowCount(4);
        splitWithList.setFont(Theme.BODY);
        splitWithList.setBackground(Theme.WHITE);
        setLayout(new BorderLayout());
        setBackground(Theme.BACKGROUND);
        navigationBar = new NavigationBar(
                viewManagerModel, ViewNames.EXPENSE, this::showExpensesPage);
        add(navigationBar, BorderLayout.WEST);
        pages.setOpaque(false);
        expensesToPayList.setLayout(new BoxLayout(expensesToPayList, BoxLayout.Y_AXIS));
        expensesToPayList.setOpaque(false);
        expensesMadeList.setLayout(new BoxLayout(expensesMadeList, BoxLayout.Y_AXIS));
        expensesMadeList.setOpaque(false);
        pages.add(buildExpensesPage(), EXPENSES_PAGE);
        pages.add(buildAddExpensePage(), ADD_EXPENSE_PAGE);
        pageLayout.show(pages, EXPENSES_PAGE);

        JPanel content = new JPanel(new BorderLayout(0, Theme.PAD));
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(
                Theme.PAD, Theme.PAD, Theme.PAD, Theme.PAD));
        content.add(pages, BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);

        viewManagerModel.addPropertyChangeListener(e -> {
            if (ViewManagerModel.ADD_EXPENSE_REQUESTED.equals(e.getPropertyName())) {
                viewManagerModel.setActiveView(ViewNames.EXPENSE);
                showAddExpenseForm();
            } else if (ViewNames.EXPENSE.equals(viewManagerModel.getActiveView())) {
                showExpensesPage();
            }
        });
        loadFriendsViewModel.addPropertyChangeListener(e -> showFriends());
        addExpenseViewModel.addPropertyChangeListener(e -> showResult());
    }

    private JPanel buildExpensesPage() {
        JPanel page = new JPanel(new BorderLayout(0, Theme.PAD));
        page.setOpaque(false);
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(Theme.label("Expenses", Theme.TITLE, Theme.TEXT), BorderLayout.WEST);
        JButton addButton = Theme.primaryButton("+ Add expense");
        addButton.addActionListener(event -> showAddExpenseForm());
        header.add(addButton, BorderLayout.EAST);
        page.add(header, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(2, 1, 0, Theme.GAP));
        cards.setOpaque(false);
        JScrollPane payScroll = new JScrollPane(expensesToPayList);
        payScroll.setBorder(BorderFactory.createEmptyBorder());
        payScroll.setOpaque(false);
        payScroll.getViewport().setOpaque(false);
        JPanel payCard = Theme.card();
        payCard.setLayout(new BorderLayout(0, Theme.GAP));
        payCard.add(Theme.label("Confirmed expenses you owe", Theme.HEADING, Theme.TEXT),
                BorderLayout.NORTH);
        payCard.add(payScroll, BorderLayout.CENTER);
        JButton notificationsButton = Theme.secondaryButton("Open notifications");
        notificationsButton.addActionListener(
                event -> viewManagerModel.setActiveView(ViewNames.NOTIFICATIONS));
        payCard.add(notificationsButton, BorderLayout.SOUTH);
        JScrollPane madeScroll = new JScrollPane(expensesMadeList);
        madeScroll.setBorder(BorderFactory.createEmptyBorder());
        madeScroll.setOpaque(false);
        madeScroll.getViewport().setOpaque(false);
        JPanel madeCard = Theme.card();
        madeCard.setLayout(new BorderLayout(0, Theme.GAP));
        madeCard.add(Theme.label("Expenses you made", Theme.HEADING, Theme.TEXT),
                BorderLayout.NORTH);
        madeCard.add(madeScroll, BorderLayout.CENTER);
        cards.add(payCard);
        cards.add(madeCard);
        page.add(cards, BorderLayout.CENTER);
        return page;
    }

    private JPanel buildAddExpensePage() {
        JPanel page = new JPanel(new BorderLayout(0, Theme.PAD));
        page.setOpaque(false);
        page.add(Theme.label("Add an expense", Theme.TITLE, Theme.TEXT), BorderLayout.NORTH);
        page.add(buildForm(), BorderLayout.CENTER);
        return page;
    }

    /**
     * Sets the controller used to add expenses.
     *
     * @param addExpenseController the add expense controller
     */
    public void setAddExpenseController(
            AddIndExpenseController addExpenseController) {
        this.addExpenseController = addExpenseController;
    }

    /**
     * Sets the controller used to load the user's friends.
     *
     * @param loadFriendsController the load friends controller
     */
    public void setLoadFriendsController(
            LoadFriendsController loadFriendsController) {
        this.loadFriendsController = loadFriendsController;
    }

    public void setRemoveExpenseController(
            RemoveIndExpenseController controller, RemoveIndExpenseViewModel viewModel) {
        removeExpenseController = controller;
        removeExpenseViewModel = viewModel;
    }

    public void setViewDashboard(
            ViewDashboardController controller, ViewDashboardViewModel viewModel) {
        viewDashboardController = controller;
        viewDashboardViewModel = viewModel;
        viewModel.addPropertyChangeListener(event -> showExpensesToPay());
    }

    public void setCurrentUserIdSupplier(Supplier<UUID> supplier) {
        currentUserIdSupplier = supplier;
    }

    public void showAddExpenseForm() {
        navigationBar.setAddExpenseActive(true);
        pageLayout.show(pages, ADD_EXPENSE_PAGE);
    }

    private void showExpensesPage() {
        navigationBar.setAddExpenseActive(false);
        pageLayout.show(pages, EXPENSES_PAGE);
        statusLabel.setText(" ");
        if (loadFriendsController != null) loadFriendsController.execute();
        refreshExpenses();
    }

    /**
     * Adds a person to the "Split with" list.
     *
     * @param name the person's name
     */
    public void addPerson(String name) {
        friendListModel.addElement(name);
    }

    private void showFriends() {
        friendListModel.clear();
        friendIds = loadFriendsViewModel.getFriendIds();
        for (String name : loadFriendsViewModel.getFriendDisplayNames()) {
            addPerson(name);
        }

        if (loadFriendsViewModel.getErrorMessage() != null) {
            statusLabel.setText(loadFriendsViewModel.getErrorMessage());
        } else if (friendIds.isEmpty()) {
            statusLabel.setText("Add a friend before splitting an expense.");
        }
    }

    private JPanel buildForm() {
        JPanel fields = new JPanel(new GridLayout(2, 2, Theme.PAD, Theme.PAD));
        fields.setOpaque(false);
        fields.add(new LabelledField("What was it for?", descriptionField));
        fields.add(new LabelledField("Total amount in your account currency", amountField));
        fields.add(new LabelledField("Paid by", paidByBox));
        fields.add(new LabelledField("Category", categoryBox));

        JPanel split = new JPanel(new BorderLayout());
        split.setOpaque(false);
        split.add(Theme.label("Split equally between friends", Theme.SMALL, Theme.MUTED),
                BorderLayout.NORTH);
        JScrollPane friendScrollPane = new JScrollPane(splitWithList);
        friendScrollPane.setPreferredSize(new Dimension(200, 96));
        split.add(friendScrollPane, BorderLayout.CENTER);

        JButton cancelButton = Theme.secondaryButton("Cancel");
        JButton addButton = Theme.primaryButton("Add expense");
        cancelButton.addActionListener(e -> showExpensesPage());
        addButton.addActionListener(e -> addExpense());

        JPanel buttons =
                new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.GAP, 0));
        buttons.setOpaque(false);
        buttons.add(statusLabel);
        buttons.add(cancelButton);
        buttons.add(addButton);

        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(0, Theme.PAD));
        card.add(fields, BorderLayout.NORTH);
        card.add(split, BorderLayout.CENTER);
        card.add(buttons, BorderLayout.SOUTH);

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(card, BorderLayout.NORTH);
        return holder;
    }

    private void addExpense() {
        if (addExpenseController == null) {
            statusLabel.setText("Adding expenses is not available.");
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(amountField.getText().trim());
        } catch (NumberFormatException exception) {
            statusLabel.setText("Enter the amount as a number, e.g., 12.50.");
            return;
        }

        List<UUID> selectedFriendIds =
                Arrays.stream(splitWithList.getSelectedIndices())
                        .mapToObj(friendIds::get)
                        .toList();

        addExpenseController.execute(selectedFriendIds,
                descriptionField.getText(), amount);
    }

    private void showResult() {
        AddIndExpenseViewModel.State state = addExpenseViewModel.getState();
        if (!replacingExpenseIds.isEmpty()) {
            List<UUID> oldExpenseIds = replacingExpenseIds;
            replacingExpenseIds = List.of();
            if (state.errorMessage() != null) {
                statusLabel.setText(state.errorMessage());
                JOptionPane.showMessageDialog(
                        this, state.errorMessage(), "Unable to update expense",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }
            String removeError = removeExpenses(oldExpenseIds);
            String message = removeError == null
                    ? "Expense updated. It is waiting for your friend's confirmation."
                    : "The new expense was created, but the original could not be removed: "
                            + removeError;
            statusLabel.setText(removeError == null
                    ? "Waiting for confirmation." : "Replacement created; original remains.");
            refreshExpenses();
            JOptionPane.showMessageDialog(
                    this, message, removeError == null ? "Expense updated" : "Update incomplete",
                    removeError == null
                            ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (state.errorMessage() != null) {
            statusLabel.setText(state.errorMessage());
            return;
        }
        int friendCount = state.expenseIds().size();
        String confirmation =
                friendCount == 1
                        ? "Expense added. It is waiting for your friend's confirmation."
                        : "Expense split with " + friendCount
                                + " friends. It is waiting for their confirmation.";
        statusLabel.setText("Waiting for confirmation.");
        descriptionField.setText("");
        amountField.setText("");
        splitWithList.clearSelection();
        refreshExpenses();
        JOptionPane.showMessageDialog(
                this, confirmation, "Expense submitted", JOptionPane.INFORMATION_MESSAGE);
    }

    private void refreshExpenses() {
        UUID userId = currentUserIdSupplier.get();
        if (viewDashboardController != null && userId != null) {
            viewDashboardController.execute(userId);
        } else {
            showExpensesToPay();
        }
    }

    private String removeExpenses(List<UUID> expenseIds) {
        int failures = 0;
        String firstError = null;
        for (UUID expenseId : expenseIds) {
            removeExpenseController.execute(expenseId);
            String error = removeExpenseViewModel.getState().errorMessage();
            if (error != null) {
                failures++;
                if (firstError == null) firstError = error;
            }
        }
        return failures == 0 ? null
                : failures + " expense(s) could not be removed: " + firstError;
    }

    private void showExpensesToPay() {
        expensesToPayList.removeAll();
        expensesMadeList.removeAll();
        List<String> expenses =
                viewDashboardViewModel == null
                        ? List.of()
                        : viewDashboardViewModel.getExpensesToPay();
        if (viewDashboardViewModel != null && viewDashboardViewModel.getError() != null) {
            expensesToPayList.add(Theme.label(
                    viewDashboardViewModel.getError(), Theme.BODY, Theme.MUTED));
        } else if (expenses.isEmpty()) {
            expensesToPayList.add(
                    Theme.label("You have no confirmed expenses to pay.", Theme.BODY, Theme.MUTED));
        } else {
            for (String expense : expenses) {
                JLabel row = Theme.label(expense, Theme.BODY, Theme.TEXT);
                row.setBorder(BorderFactory.createEmptyBorder(0, 0, Theme.PAD, 0));
                expensesToPayList.add(row);
            }
        }
        List<RecentExpense> created = viewDashboardViewModel == null
                ? List.of() : viewDashboardViewModel.getExpensesCreated();
        if (viewDashboardViewModel != null && viewDashboardViewModel.getError() != null) {
            expensesMadeList.add(Theme.label(
                    viewDashboardViewModel.getError(), Theme.BODY, Theme.MUTED));
        } else if (created.isEmpty()) {
            expensesMadeList.add(
                    Theme.label("You have no active expenses you created.", Theme.BODY, Theme.MUTED));
        } else {
            for (RecentExpense expense : created) {
                CurrencyType currency = expense.payerCurrency();
                String amountText;
                try {
                    double amount = ExpenseFactory.convertAmount(
                            expense.amount(), CurrencyType.USD, currency);
                    amountText = currency.formatAmount(amount);
                } catch (IllegalStateException exception) {
                    amountText = CurrencyType.USD.formatAmount(expense.amount())
                            + " (conversion unavailable: " + exception.getMessage() + ")";
                }
                String status = "pending".equalsIgnoreCase(expense.status())
                        ? "pending confirmation" : expense.status();
                JPanel row = new JPanel(new BorderLayout(Theme.GAP, 0));
                row.setOpaque(false);
                row.add(Theme.label(
                        expense.description() + " with " + expense.otherName() + " \u00B7 "
                                + amountText
                                + " \u00B7 " + status, Theme.BODY, Theme.TEXT),
                        BorderLayout.CENTER);
                JButton editButton = Theme.secondaryButton("Edit");
                editButton.setEnabled(expense.expenseId() != null
                        && expense.otherParticipantId() != null);
                editButton.addActionListener(event -> editExpense(expense));
                row.add(editButton, BorderLayout.EAST);
                row.setBorder(BorderFactory.createEmptyBorder(0, 0, Theme.PAD, 0));
                expensesMadeList.add(row);
            }
        }
        expensesToPayList.revalidate();
        expensesToPayList.repaint();
        expensesMadeList.revalidate();
        expensesMadeList.repaint();
    }

    private void editExpense(RecentExpense expense) {
        if (addExpenseController == null || removeExpenseController == null
                || removeExpenseViewModel == null) {
            JOptionPane.showMessageDialog(
                    this, "Editing expenses is not available.", "Unable to edit expense",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (loadFriendsController != null) loadFriendsController.execute();
        List<RecentExpense> splitExpenses = expensesInSplit(expense);
        List<UUID> existingFriendIds = splitExpenses.stream()
                .map(RecentExpense::otherParticipantId)
                .filter(Objects::nonNull)
                .toList();
        JTextField description = Theme.textField();
        description.setText(expense.description());
        JTextField amount = Theme.textField();
        double totalAmount = splitExpenses.stream().mapToDouble(RecentExpense::amount).sum();
        try {
            amount.setText(String.format(
                    java.util.Locale.ROOT, "%.2f",
                    ExpenseFactory.convertAmount(
                            totalAmount, CurrencyType.USD, expense.payerCurrency())));
        } catch (IllegalStateException exception) {
            int choice = JOptionPane.showOptionDialog(
                    this, "Currency conversion is unavailable: " + exception.getMessage(),
                    "Unable to edit expense", JOptionPane.DEFAULT_OPTION,
                    JOptionPane.ERROR_MESSAGE, null,
                    new String[] {"Delete expense", "Cancel"}, "Cancel");
            if (choice == 0) deleteExpenses(splitExpenses);
            return;
        }
        List<JCheckBox> friendChecks = new ArrayList<>();
        List<UUID> selectableFriendIds = new ArrayList<>();
        List<UUID> availableFriendIds = loadFriendsViewModel.getFriendIds();
        List<String> friendNames = loadFriendsViewModel.getFriendDisplayNames();
        for (int i = 0; i < Math.min(availableFriendIds.size(), friendNames.size()); i++) {
            UUID friendId = availableFriendIds.get(i);
            friendChecks.add(friendCheckBox(friendNames.get(i), existingFriendIds.contains(friendId)));
            selectableFriendIds.add(friendId);
        }
        for (RecentExpense splitExpense : splitExpenses) {
            UUID friendId = splitExpense.otherParticipantId();
            if (friendId != null && !selectableFriendIds.contains(friendId)) {
                String name = splitExpense.otherName() == null
                        ? "Existing participant" : splitExpense.otherName();
                friendChecks.add(friendCheckBox(name, true));
                selectableFriendIds.add(friendId);
            }
        }
        JPanel friendChoices = new JPanel();
        friendChoices.setLayout(new BoxLayout(friendChoices, BoxLayout.Y_AXIS));
        friendChecks.forEach(friendChoices::add);
        JScrollPane friendScroll = new JScrollPane(friendChoices);
        friendScroll.setPreferredSize(new Dimension(320, 120));
        JPanel fields = new JPanel(new GridLayout(0, 2, Theme.GAP, Theme.GAP));
        fields.add(new JLabel("Description"));
        fields.add(description);
        fields.add(new JLabel("Amount"));
        fields.add(amount);
        fields.add(new JLabel("Split among"));
        fields.add(friendScroll);
        String[] actions = {"Save changes", "Delete expense", "Cancel"};
        int choice = JOptionPane.showOptionDialog(
                this, fields, "Edit expense details",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
                null, actions, actions[0]);
        if (choice == 1) {
            int confirm = JOptionPane.showConfirmDialog(
                    this, "Delete this expense and its split shares?",
                    "Delete expense", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (confirm == JOptionPane.YES_OPTION) {
                deleteExpenses(splitExpenses);
            }
            return;
        }
        if (choice != 0) {
            return;
        }
        List<UUID> selectedFriendIds = new ArrayList<>();
        for (int i = 0; i < friendChecks.size(); i++) {
            if (friendChecks.get(i).isSelected()) {
                selectedFriendIds.add(selectableFriendIds.get(i));
            }
        }
        if (selectedFriendIds.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this, "Select at least one friend to split the expense with.",
                    "No friends selected", JOptionPane.ERROR_MESSAGE);
            return;
        }
        double newAmount;
        try {
            newAmount = Double.parseDouble(amount.getText().trim());
        } catch (NumberFormatException exception) {
            JOptionPane.showMessageDialog(
                    this, "Enter the amount as a number, e.g., 12.50.",
                    "Invalid amount", JOptionPane.ERROR_MESSAGE);
            return;
        }
        replacingExpenseIds = splitExpenses.stream()
                .map(RecentExpense::expenseId)
                .filter(Objects::nonNull)
                .toList();
        addExpenseController.execute(
                selectedFriendIds, description.getText(), newAmount);
    }

    private List<RecentExpense> expensesInSplit(RecentExpense selected) {
        if (selected.date() == null || viewDashboardViewModel == null) {
            return List.of(selected);
        }
        List<RecentExpense> split = viewDashboardViewModel.getExpensesCreated().stream()
                .filter(item -> selected.date().equals(item.date()))
                .filter(item -> Objects.equals(selected.description(), item.description()))
                .toList();
        return split.isEmpty() ? List.of(selected) : split;
    }

    private void deleteExpenses(List<RecentExpense> expenses) {
        List<UUID> expenseIds = expenses.stream()
                .map(RecentExpense::expenseId)
                .filter(Objects::nonNull)
                .toList();
        String error = removeExpenses(expenseIds);
        refreshExpenses();
        JOptionPane.showMessageDialog(
                this,
                error == null ? "Expense deleted." : "Expense deletion incomplete: " + error,
                error == null ? "Expense deleted" : "Delete incomplete",
                error == null ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
    }

    private static JCheckBox friendCheckBox(String name, boolean selected) {
        JCheckBox checkBox = new JCheckBox(name, selected);
        checkBox.setFont(Theme.BODY);
        checkBox.setOpaque(false);
        return checkBox;
    }

    private static JComboBox<String> styledBox(String[] options) {
        JComboBox<String> box = new JComboBox<>(options);
        box.setFont(Theme.BODY);
        box.setBackground(Theme.WHITE);
        return box;
    }
}
