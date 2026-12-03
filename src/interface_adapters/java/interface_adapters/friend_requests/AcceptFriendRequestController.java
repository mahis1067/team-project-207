package interface_adapters.friend_requests;

import app_buisness_rules.friend_requests.AcceptFriendRequestInputBoundary;
import app_buisness_rules.friend_requests.AcceptFriendRequestInputData;
import java.util.UUID;

/** Controller for accepting a friend request. */
public class AcceptFriendRequestController {
  private final AcceptFriendRequestInputBoundary interactor;

  /**
   * Creates the controller.
   *
   * @param interactor accept-request interactor
   */
  public AcceptFriendRequestController(AcceptFriendRequestInputBoundary interactor) {
    this.interactor = interactor;
  }

  /**
   * Executes the accept-friend-request use case.
   *
   * @param notificationId the request notification
   * @param requesterId the user who sent the request
   * @param receiverId the user accepting the request
   */
  public void execute(UUID notificationId, UUID requesterId, UUID receiverId) {
    interactor.execute(
        new AcceptFriendRequestInputData(notificationId, requesterId, receiverId));
  }
}
