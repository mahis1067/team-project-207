package app_business_rules.friend_requests;

import java.util.UUID;

/** Interactor for accepting a friend request. */
public class AcceptFriendRequestInteractor implements AcceptFriendRequestInputBoundary {
  private final AcceptFriendRequestDataAccessInterface dataAccess;
  private final AcceptFriendRequestOutputBoundary presenter;

  /**
   * Creates the accept-friend-request interactor.
   *
   * @param dataAccess friendship persistence
   * @param presenter output presenter
   */
  public AcceptFriendRequestInteractor(
      AcceptFriendRequestDataAccessInterface dataAccess,
      AcceptFriendRequestOutputBoundary presenter) {
    this.dataAccess = dataAccess;
    this.presenter = presenter;
  }

  @Override
  public void execute(AcceptFriendRequestInputData input) {
    if (input.notificationId() == null
        || input.requesterId() == null
        || input.receiverId() == null) {
      presenter.prepareFailView("Notification id and both user ids are required.");
      return;
    }
    if (input.requesterId().equals(input.receiverId())) {
      presenter.prepareFailView("Cannot accept a friend request from yourself.");
      return;
    }
    try {
      UUID friendshipId =
          dataAccess.acceptRequest(
              input.notificationId(), input.requesterId(), input.receiverId());
      if (friendshipId == null) {
        presenter.prepareFailView("Friend request was already handled.");
        return;
      }
      presenter.prepareSuccessView(
          new AcceptFriendRequestOutputData(friendshipId, "ADDED"));
    } catch (RuntimeException exception) {
      presenter.prepareFailView(
          exception.getMessage() == null
              ? "Unable to accept friend request."
              : exception.getMessage());
    }
  }
}
