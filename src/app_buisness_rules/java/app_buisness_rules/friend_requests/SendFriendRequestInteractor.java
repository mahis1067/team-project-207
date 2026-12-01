package app_buisness_rules.friend_requests;

import app_buisness_rules.notifications.NotificationEventGateway;
import entities.users.Friendship;
import entities.users.FriendshipFactory;
import entities.users.FriendshipStatus;
import entities.users.User;
import entities.users.UserFactory;
import java.time.LocalDateTime;
import java.util.Collections;

/** Interactor for sending a friend request. */
public class SendFriendRequestInteractor implements SendFriendRequestInputBoundary {
  private final SendFriendRequestDataAccessInterface dataAccess;
  private final SendFriendRequestOutputBoundary presenter;
  private final NotificationEventGateway notifications;

  /**
   * Creates the send-friend-request interactor.
   *
   * @param dataAccess friendship persistence
   * @param presenter output presenter
   */
  public SendFriendRequestInteractor(
      SendFriendRequestDataAccessInterface dataAccess,
      SendFriendRequestOutputBoundary presenter) {
    this(dataAccess, presenter, null);
  }

  /**
   * Creates an interactor with notification publishing.
   *
   * @param dataAccess friendship persistence
   * @param presenter output presenter
   * @param notifications notification event gateway
   */
  public SendFriendRequestInteractor(
      SendFriendRequestDataAccessInterface dataAccess,
      SendFriendRequestOutputBoundary presenter,
      NotificationEventGateway notifications) {
    this.dataAccess = dataAccess;
    this.presenter = presenter;
    this.notifications = notifications;
  }

  @Override
  public void execute(SendFriendRequestInputData input) {
    if (input.senderId() == null) {
      presenter.prepareFailView("Sender id is required.");
      return;
    }
    if (input.receiverUsername() == null || input.receiverUsername().isBlank()) {
      presenter.prepareFailView("Receiver username is required.");
      return;
    }
    try {
      User receiver = dataAccess.getUserByUsername(input.receiverUsername());
      if (receiver == null) {
        presenter.prepareFailView("Receiver does not exist.");
        return;
      }
      if (input.senderId().equals(receiver.getUserId())) {
        presenter.prepareFailView("Cannot send a friend request to yourself.");
        return;
      }
      if (dataAccess.getFriendship(input.senderId(), receiver.getUserId()) != null) {
        presenter.prepareFailView("A friendship or friend request already exists.");
        return;
      }
      User sender = UserFactory.create(
          input.senderId(), "", "", "", "", Collections.emptyList());
      Friendship friendship = FriendshipFactory.create(
          sender,
          receiver,
          FriendshipStatus.SENT_REQUEST,
          LocalDateTime.now());
      dataAccess.saveFriendship(friendship);
      if (notifications != null) {
        try {
          notifications.friendRequestSent(input.senderId(), receiver.getUserId());
        } catch (RuntimeException notificationFailure) {
          // Friendship was saved; notification delivery is best-effort.
          java.util.logging.Logger.getLogger(
              SendFriendRequestInteractor.class.getName())
              .log(java.util.logging.Level.WARNING,
                  "Friend request saved, but notification publishing failed.",
                  notificationFailure);
        }
      }
      presenter.prepareSuccessView(
          new SendFriendRequestOutputData(
              input.senderId(),
              receiver.getUserId(),
              "SENT_REQUEST"));
    } catch (RuntimeException exception) {
      presenter.prepareFailView(exception.getMessage());
    }
  }
}
