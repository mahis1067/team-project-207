package frameworks_and_drivers.view;

import interface_adapters.load_notifications.NotificationItem;
import interface_adapters.friend_requests.AcceptFriendRequestController;
import interface_adapters.friend_requests.AcceptFriendRequestViewModel;
import interface_adapters.friend_requests.DenyFriendRequestController;
import interface_adapters.friend_requests.DenyFriendRequestViewModel;
import interface_adapters.view_manager.ViewManagerModel;
import interface_adapters.view_manager.ViewNames;
import entities.users.CurrencyType;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/**
 * Screen listing friend requests and expenses that need the user's answer, plus answers the user
 * already received.
 */
public class NotificationsView extends JPanel {

  /** Used to send the user to the right screen. */
  private final ViewManagerModel viewManagerModel;

  /** Width of every notification button, so the cards line up. */
  private static final int BUTTON_WIDTH = 110;

  /** Width of the Confirmed / Denied pills, so the messages line up. */
  private static final int PILL_WIDTH = 100;

  /** Notifications that still need an answer. */
  private final JPanel actionCards = verticalPanel();

  /** Notifications that were already answered. */
  private final JPanel earlierCards = verticalPanel();

  /** Shown when nothing needs an answer. */
  private final JLabel emptyLabel = Theme.label("You're all caught up.", Theme.BODY, Theme.MUTED);

  /** Heading above the answered notifications. */
  private final JLabel earlierLabel = Theme.label("Earlier", Theme.HEADING, Theme.MUTED);

  /** Number of notifications that still need an answer. */
  private int pendingCount;

  /** Loading or error message for the notification inbox. */
  private final JLabel statusLabel = Theme.label("", Theme.BODY, Theme.MUTED);
  private Supplier<UUID> currentUserIdSupplier = () -> null;
  private AcceptFriendRequestController acceptController;
  private AcceptFriendRequestViewModel acceptViewModel;
  private DenyFriendRequestController denyController;
  private DenyFriendRequestViewModel denyViewModel;
  private BiConsumer<NotificationItem, UUID> confirmExpenseAction;
  private BiConsumer<NotificationItem, UUID> denyExpenseAction;
  private BiConsumer<NotificationItem, UUID> payExpenseAction;
  private Runnable refreshAction = () -> {};

  /**
   * Builds the notifications screen.
   *
   * @param viewManagerModel the model used to switch screens
   */
  public NotificationsView(ViewManagerModel viewManagerModel) {
    this.viewManagerModel = viewManagerModel;
    setLayout(new BorderLayout());
    setBackground(Theme.BACKGROUND);
    add(new NavigationBar(viewManagerModel, ViewNames.NOTIFICATIONS), BorderLayout.WEST);

    statusLabel.setVisible(false);
    statusLabel.setAlignmentX(LEFT_ALIGNMENT);
    earlierLabel.setVisible(false);
    earlierLabel.setBorder(BorderFactory.createEmptyBorder(Theme.PAD, 0, Theme.GAP, 0));
    emptyLabel.setAlignmentX(LEFT_ALIGNMENT);
    earlierLabel.setAlignmentX(LEFT_ALIGNMENT);
    actionCards.setAlignmentX(LEFT_ALIGNMENT);
    earlierCards.setAlignmentX(LEFT_ALIGNMENT);

    JPanel body = verticalPanel();
    body.add(statusLabel);
    body.add(emptyLabel);
    body.add(actionCards);
    body.add(earlierLabel);
    body.add(earlierCards);

    JPanel holder = new JPanel(new BorderLayout());
    holder.setOpaque(false);
    holder.add(body, BorderLayout.NORTH);

    JScrollPane scroll = new JScrollPane(holder);
    scroll.setBorder(BorderFactory.createEmptyBorder());
    scroll.setOpaque(false);
    scroll.getViewport().setOpaque(false);

    JPanel content = new JPanel(new BorderLayout(0, Theme.PAD));
    content.setOpaque(false);
    content.setBorder(BorderFactory.createEmptyBorder(Theme.PAD, Theme.PAD, Theme.PAD, Theme.PAD));
    content.add(Theme.label("Notifications", Theme.TITLE, Theme.TEXT), BorderLayout.NORTH);
    content.add(scroll, BorderLayout.CENTER);
    add(content, BorderLayout.CENTER);
  }

  private static JComponent taggedMessage(String type, String message) {
    JPanel content = verticalPanel();
    content.add(Theme.tag(type, Theme.CARD_BORDER, Theme.MUTED));
    JLabel text = plainMessage(message);
    content.add(text);
    return content;
  }

  public void setCurrentUserIdSupplier(Supplier<UUID> supplier) {
    currentUserIdSupplier = supplier;
  }

  public void setFriendRequestActions(
      AcceptFriendRequestController acceptController,
      AcceptFriendRequestViewModel acceptViewModel,
      DenyFriendRequestController denyController,
      DenyFriendRequestViewModel denyViewModel) {
    this.acceptController = acceptController;
    this.acceptViewModel = acceptViewModel;
    this.denyController = denyController;
    this.denyViewModel = denyViewModel;
  }

  public void setRefreshAction(Runnable action) {
    refreshAction = action == null ? () -> {} : action;
  }

  public void setExpenseActions(
      BiConsumer<NotificationItem, UUID> confirm,
      BiConsumer<NotificationItem, UUID> deny,
      BiConsumer<NotificationItem, UUID> pay) {
    confirmExpenseAction = confirm;
    denyExpenseAction = deny;
    payExpenseAction = pay;
  }

  /**
   * Shows a friend request. Both buttons open the Friends screen.
   *
   * @param name the person who sent the request
   */
  public void addFriendRequest(String name) {
    addActionCard(
        "Friend request",
        bold(name) + " wants to add you as a friend.",
        "Accept",
        "Deny",
        ViewNames.FRIENDS);
  }

  /**
   * Shows an expense the user needs to confirm. Both buttons open the Expense screen.
   *
   * @param name the person who added the expense
   * @param description what the expense was for
   * @param share the user's share, e.g. "12.50"
   */
  public void addExpense(String name, String description, String share) {
    addExpense(name, description, share, CurrencyType.USD);
  }

  /**
   * Shows an expense using the recipient's preferred currency.
   *
   * @param name the person who added the expense
   * @param description what the expense was for
   * @param share the user's share as a numeric string
   * @param currencyType the recipient's currency
   */
  public void addExpense(
      String name, String description, String share, CurrencyType currencyType) {
    addActionCard(
        "Expense",
        bold(name)
            + " added “"
            + description
            + "”. Your share is "
            + currencyType.formatAmount(Double.parseDouble(share))
            + ".",
        "Confirm",
        "Deny",
        ViewNames.EXPENSE);
  }

  /**
   * Shows an answer the user already received, under "Earlier".
   *
   * @param status the result label, such as Confirmed, Denied, or Paid
   * @param message the notification text
   * @param confirmed true for a green success tag, false for a red denial tag
   */
  public void addEarlier(String status, String message, boolean confirmed) {
    JComponent pill;
    pill = Theme.tag(status, confirmed ? Theme.GREEN : Theme.RED,
        confirmed ? Theme.TEXT : Theme.WHITE);
    sizeToWidth(pill, PILL_WIDTH);
    JPanel pillHolder = new JPanel(new GridBagLayout());
    pillHolder.setOpaque(false);
    pillHolder.add(pill);

    JPanel card = Theme.card();
    card.setLayout(new BorderLayout(Theme.PAD, 0));
    card.add(pillHolder, BorderLayout.WEST);
    card.add(plainMessage(message), BorderLayout.CENTER);
    addCard(earlierCards, card);
    earlierLabel.setVisible(true);
  }

  /**
   * Returns how many notifications still need an answer.
   *
   * @return the number of pending notifications
   */
  public int getPendingCount() {
    return pendingCount;
  }

  /** Removes all displayed notification cards and messages. */
  public void clearNotifications() {
    actionCards.removeAll();
    earlierCards.removeAll();
    pendingCount = 0;
    statusLabel.setText("");
    statusLabel.setVisible(false);
    earlierLabel.setVisible(false);
    emptyLabel.setVisible(true);
    revalidate();
    repaint();
  }

  /** Displays the notification loading state. */
  public void showLoading() {
    clearNotifications();
    emptyLabel.setVisible(false);
    statusLabel.setText("Loading notifications...");
    statusLabel.setVisible(true);
  }

  /**
   * Displays a loading failure without retaining old notifications.
   *
   * @param message the error message
   */
  public void showLoadingError(String message) {
    clearNotifications();
    emptyLabel.setVisible(false);
    statusLabel.putClientProperty("html.disable", Boolean.TRUE);
    statusLabel.setText(message);
    statusLabel.setVisible(true);
  }

  /**
   * Replaces the inbox with the latest notification items.
   *
   * @param notifications the notification presentation items
   */
  public void showNotifications(List<NotificationItem> notifications) {
    clearNotifications();

    for (NotificationItem item : notifications) {
      switch (item.type()) {
        case NEW_FRIEND_REQUEST -> addFriendRequest(item);
        case NEW_EXPENSE_ADDED -> addExpenseNotification(item);
        case FRIEND_REQUEST_DENIED, EXPENSE_DENIED ->
            addEarlier("Denied", item.message(), false);
        case EXPENSE_CONFIRMED -> addEarlier("Confirmed", item.message(), true);
        case EXPENSE_PAID -> addEarlier("Paid", item.message(), true);
        default -> throw new IllegalArgumentException(
            "Unsupported notification type: " + item.type());
      }
    }

    emptyLabel.setVisible(notifications.isEmpty());
    revalidate();
    repaint();
  }

  private void addNotificationMessage(String message, String buttonText, String targetView) {
    JPanel card = Theme.card();
    card.setLayout(new BorderLayout(Theme.PAD, 0));

    JLabel label = Theme.label("", Theme.BODY, Theme.TEXT);
    label.putClientProperty("html.disable", Boolean.TRUE);
    label.setText(message);

    card.add(label, BorderLayout.CENTER);

    if (buttonText != null) {
      JButton button = Theme.secondaryButton(buttonText);
      button.addActionListener(event -> viewManagerModel.setActiveView(targetView));
      card.add(button, BorderLayout.EAST);
      addCard(actionCards, card);
      pendingCount++;
    } else {
      addCard(earlierCards, card);
      earlierLabel.setVisible(true);
    }
    emptyLabel.setVisible(false);
  }

  private void addExpenseNotification(NotificationItem item) {
    JPanel card = Theme.card();
    card.setLayout(new BorderLayout(Theme.PAD, 0));
    card.add(taggedMessage("Expense", item.message()), BorderLayout.CENTER);

    boolean confirmed = "confirmed".equalsIgnoreCase(item.expenseStatus());
    JPanel buttons = new JPanel(new GridLayout(1, confirmed ? 1 : 2, Theme.GAP, 0));
    buttons.setOpaque(false);
    if (confirmed) {
      JButton paid = Theme.primaryButton("Mark paid");
      paid.addActionListener(event -> answerExpense(item, payExpenseAction));
      buttons.add(paid);
    } else {
      JButton confirm = Theme.primaryButton("Confirm");
      JButton deny = Theme.secondaryButton("Deny");
      confirm.addActionListener(event -> answerExpense(item, confirmExpenseAction));
      deny.addActionListener(event -> answerExpense(item, denyExpenseAction));
      buttons.add(confirm);
      buttons.add(deny);
    }
    card.add(buttons, BorderLayout.EAST);
    addCard(actionCards, card);
    pendingCount++;
    emptyLabel.setVisible(false);
  }

  private void answerExpense(
      NotificationItem item, BiConsumer<NotificationItem, UUID> action) {
    UUID userId = currentUserIdSupplier.get();
    if (userId == null || item.expenseId() == null) {
      showActionError("Unable to identify this expense.");
      return;
    }
    if (action == null) {
      showActionError("Expense actions are not available.");
      return;
    }
    try {
      action.accept(item, userId);
      refreshAction.run();
    } catch (RuntimeException exception) {
      showActionError(exception.getMessage() == null
          ? "Unable to update the expense." : exception.getMessage());
    }
  }

  private void addFriendRequest(NotificationItem item) {
    JPanel card = Theme.card();
    card.setLayout(new BorderLayout(Theme.PAD, 0));
    card.add(taggedMessage("Friend request", item.message()), BorderLayout.CENTER);

    JButton acceptButton = Theme.primaryButton("Accept");
    JButton denyButton = Theme.secondaryButton("Deny");
    acceptButton.addActionListener(event -> answerFriendRequest(item, true));
    denyButton.addActionListener(event -> answerFriendRequest(item, false));
    JPanel buttons = new JPanel(new GridLayout(1, 2, Theme.GAP, 0));
    buttons.setOpaque(false);
    buttons.add(acceptButton);
    buttons.add(denyButton);
    card.add(buttons, BorderLayout.EAST);
    addCard(actionCards, card);
    pendingCount++;
    emptyLabel.setVisible(false);
  }

  private void answerFriendRequest(NotificationItem item, boolean accept) {
    UUID receiverId = currentUserIdSupplier.get();
    if (receiverId == null || item.senderId() == null) {
      showActionError("Unable to identify the friend request users.");
      return;
    }

    if (accept) {
      if (acceptController == null || acceptViewModel == null) {
        showActionError("Accepting friend requests is not available.");
        return;
      }
      acceptController.execute(item.id(), item.senderId(), receiverId);
      if (acceptViewModel.getErrorMessage() != null) {
        showActionError(acceptViewModel.getErrorMessage());
        return;
      }
    } else {
      if (denyController == null || denyViewModel == null) {
        showActionError("Denying friend requests is not available.");
        return;
      }
      denyController.execute(item.id(), receiverId, item.senderId());
      if (denyViewModel.getErrorMessage() != null) {
        showActionError(denyViewModel.getErrorMessage());
        return;
      }
    }
    refreshAction.run();
  }

  private void showActionError(String message) {
    statusLabel.putClientProperty("html.disable", Boolean.TRUE);
    statusLabel.setText(message);
    statusLabel.setVisible(true);
  }

  private void addActionCard(
      String type, String message, String yesText, String noText, String targetView) {
    JPanel tagRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
    tagRow.setOpaque(false);
    tagRow.add(Theme.tag(type, Theme.CARD_BORDER, Theme.MUTED));

    JPanel text = new JPanel(new BorderLayout(0, Theme.GAP));
    text.setOpaque(false);
    text.add(tagRow, BorderLayout.NORTH);
    text.add(html(message), BorderLayout.CENTER);

    JButton yesButton = Theme.primaryButton(yesText);
    JButton noButton = Theme.secondaryButton(noText);
    sizeToWidth(yesButton, BUTTON_WIDTH);
    sizeToWidth(noButton, BUTTON_WIDTH);
    // TODO: once the confirm expense / friend request use cases are
    //  wired here, call their controllers instead of only navigating.
    yesButton.addActionListener(e -> viewManagerModel.setActiveView(targetView));
    noButton.addActionListener(e -> viewManagerModel.setActiveView(targetView));

    JPanel buttons = new JPanel(new GridLayout(1, 2, Theme.GAP, 0));
    buttons.setOpaque(false);
    buttons.add(yesButton);
    buttons.add(noButton);
    JPanel buttonHolder = new JPanel(new GridBagLayout());
    buttonHolder.setOpaque(false);
    buttonHolder.add(buttons);

    JPanel card = Theme.card();
    card.setLayout(new BorderLayout(Theme.PAD, 0));
    card.add(text, BorderLayout.CENTER);
    card.add(buttonHolder, BorderLayout.EAST);
    addCard(actionCards, card);

    pendingCount++;
    emptyLabel.setVisible(false);
  }

  private static void addCard(JPanel list, JPanel card) {
    card.setAlignmentX(LEFT_ALIGNMENT);
    card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
    if (list.getComponentCount() > 0) {
      list.add(Box.createVerticalStrut(Theme.GAP));
    }
    list.add(card);
    list.revalidate();
    list.repaint();
  }

  private static void sizeToWidth(JComponent component, int width) {
    component.setPreferredSize(new Dimension(width, component.getPreferredSize().height));
  }

  private static JPanel verticalPanel() {
    JPanel panel = new JPanel();
    panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
    panel.setOpaque(false);
    return panel;
  }

  /** Displays notification messages without interpreting HTML. */
  private static JLabel plainMessage(String message) {
    JLabel label = Theme.label("", Theme.BODY, Theme.TEXT);
    label.putClientProperty("html.disable", Boolean.TRUE);
    label.setText(message);
    return label;
  }

  private static JLabel html(String text) {
    return Theme.label("<html>" + text + "</html>", Theme.BODY, Theme.TEXT);
  }

  private static String bold(String text) {
    return "<b>" + text + "</b>";
  }
}
