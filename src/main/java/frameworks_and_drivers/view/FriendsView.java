package frameworks_and_drivers.view;

import interface_adapters.friend_requests.SendFriendRequestController;
import interface_adapters.friend_requests.SendFriendRequestViewModel;
import interface_adapters.load_friends.LoadFriendsController;
import interface_adapters.load_friends.LoadFriendsViewModel;
import interface_adapters.view_manager.ViewManagerModel;
import interface_adapters.view_manager.ViewNames;
import java.awt.BorderLayout;
import java.util.UUID;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;

/** Screen for sending friend requests and viewing accepted friends. */
public class FriendsView extends JPanel {

  private final JTextField usernameField = Theme.textField();
  private final DefaultListModel<String> friends = new DefaultListModel<>();
  private final JLabel statusLabel = Theme.label(" ", Theme.SMALL, Theme.MUTED);
  private final LoadFriendsViewModel loadFriendsViewModel;
  private SendFriendRequestController sendFriendRequestController;
  private SendFriendRequestViewModel sendFriendRequestViewModel;
  private LoadFriendsController loadFriendsController;
  private Supplier<UUID> currentUserIdSupplier = () -> null;

  /**
   * Builds the friends screen.
   *
   * @param viewManagerModel the model used to switch screens
   * @param loadFriendsViewModel the accepted friends of the logged-in user
   */
  public FriendsView(
      ViewManagerModel viewManagerModel, LoadFriendsViewModel loadFriendsViewModel) {
    this.loadFriendsViewModel = loadFriendsViewModel;
    setLayout(new BorderLayout());
    setBackground(Theme.BACKGROUND);
    add(new NavigationBar(viewManagerModel, ViewNames.FRIENDS), BorderLayout.WEST);

    JPanel top = new JPanel(new BorderLayout(0, Theme.PAD));
    top.setOpaque(false);
    top.add(Theme.label("Friends", Theme.TITLE, Theme.TEXT), BorderLayout.NORTH);
    top.add(buildAddFriendCard(), BorderLayout.CENTER);

    JPanel content = new JPanel(new BorderLayout(0, Theme.PAD));
    content.setOpaque(false);
    content.setBorder(
        BorderFactory.createEmptyBorder(Theme.PAD, Theme.PAD, Theme.PAD, Theme.PAD));
    content.add(top, BorderLayout.NORTH);
    content.add(buildFriendsCard(), BorderLayout.CENTER);
    add(content, BorderLayout.CENTER);

    viewManagerModel.addPropertyChangeListener(
        event -> {
          if (ViewNames.FRIENDS.equals(viewManagerModel.getActiveView())
              && loadFriendsController != null) {
            loadFriendsController.execute();
          }
        });
    loadFriendsViewModel.addPropertyChangeListener(event -> showFriends());
  }

  public void setCurrentUserIdSupplier(Supplier<UUID> supplier) {
    currentUserIdSupplier = supplier;
  }

  public void setSendFriendRequest(
      SendFriendRequestController controller, SendFriendRequestViewModel viewModel) {
    sendFriendRequestController = controller;
    sendFriendRequestViewModel = viewModel;
  }

  public void setLoadFriendsController(LoadFriendsController controller) {
    loadFriendsController = controller;
  }

  private JPanel buildAddFriendCard() {
    JButton sendButton = Theme.primaryButton("Send request");
    sendButton.addActionListener(event -> sendRequest());

    JPanel row = new JPanel(new BorderLayout(Theme.GAP, 0));
    row.setOpaque(false);
    row.add(new LabelledField("Their username", usernameField), BorderLayout.CENTER);
    row.add(sendButton, BorderLayout.EAST);

    JPanel card = Theme.card();
    card.setLayout(new BorderLayout(0, Theme.GAP));
    card.add(Theme.label("Add a friend", Theme.HEADING, Theme.TEXT), BorderLayout.NORTH);
    card.add(row, BorderLayout.CENTER);
    card.add(statusLabel, BorderLayout.SOUTH);
    return card;
  }

  private JPanel buildFriendsCard() {
    JList<String> friendList = new JList<>(friends);
    friendList.setFont(Theme.BODY);
    JScrollPane scroll = new JScrollPane(friendList);
    scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

    JPanel card = Theme.card();
    card.setLayout(new BorderLayout(0, Theme.GAP));
    card.add(Theme.label("Your friends", Theme.HEADING, Theme.TEXT), BorderLayout.NORTH);
    card.add(scroll, BorderLayout.CENTER);
    return card;
  }

  private void sendRequest() {
    UUID currentUserId = currentUserIdSupplier.get();
    if (currentUserId == null) {
      statusLabel.setText("Sign in to send friend requests.");
      return;
    }
    if (sendFriendRequestController == null || sendFriendRequestViewModel == null) {
      statusLabel.setText("Sending friend requests is not available.");
      return;
    }
    sendFriendRequestController.execute(currentUserId, usernameField.getText().trim());
    if (sendFriendRequestViewModel.getErrorMessage() != null) {
      statusLabel.setText(sendFriendRequestViewModel.getErrorMessage());
      return;
    }
    usernameField.setText("");
    statusLabel.setText("Friend request sent.");
  }

  private void showFriends() {
    friends.clear();
    for (String name : loadFriendsViewModel.getFriendDisplayNames()) {
      friends.addElement(name);
    }
    if (loadFriendsViewModel.getErrorMessage() != null) {
      statusLabel.setText(loadFriendsViewModel.getErrorMessage());
    } else if (friends.isEmpty()) {
      statusLabel.setText("Add a friend before splitting an expense.");
    }
  }
}
