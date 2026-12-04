package frameworks_and_drivers.view;

import interface_adapters.individual_expenses.AddIndExpenseController;
import interface_adapters.individual_expenses.AddIndExpenseViewModel;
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
    /** Holds the result of adding an expense. */
    private final AddIndExpenseViewModel addExpenseViewModel;
    /** Holds the user's friends once they are loaded. */
    private final LoadFriendsViewModel loadFriendsViewModel;
    private final CardLayout pageLayout = new CardLayout();
    private final JPanel pages = new JPanel(pageLayout);
    private final JPanel expensesToPayList = new JPanel();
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
        add(new NavigationBar(viewManagerModel, ViewNames.EXPENSE),
                BorderLayout.WEST);
        pages.setOpaque(false);
        expensesToPayList.setLayout(new BoxLayout(expensesToPayList, BoxLayout.Y_AXIS));
        expensesToPayList.setOpaque(false);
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
                pageLayout.show(pages, EXPENSES_PAGE);
                statusLabel.setText(" ");
                if (loadFriendsController != null) loadFriendsController.execute();
                refreshExpenses();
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

        JScrollPane scroll = new JScrollPane(expensesToPayList);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(0, Theme.GAP));
        card.add(Theme.label("Confirmed expenses you owe", Theme.HEADING, Theme.TEXT),
                BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        JButton notificationsButton = Theme.secondaryButton("Open notifications");
        notificationsButton.addActionListener(
                event -> viewManagerModel.setActiveView(ViewNames.NOTIFICATIONS));
        card.add(notificationsButton, BorderLayout.SOUTH);
        page.add(card, BorderLayout.CENTER);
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
        pageLayout.show(pages, ADD_EXPENSE_PAGE);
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
        cancelButton.addActionListener(e ->
                pageLayout.show(pages, EXPENSES_PAGE));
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

    private void showExpensesToPay() {
        expensesToPayList.removeAll();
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
        expensesToPayList.revalidate();
        expensesToPayList.repaint();
    }

    private static JComboBox<String> styledBox(String[] options) {
        JComboBox<String> box = new JComboBox<>(options);
        box.setFont(Theme.BODY);
        box.setBackground(Theme.WHITE);
        return box;
    }
}
