package app_business_rules.friend_requests;

import java.util.UUID;

/** Persistence boundary for accepting friend requests. */
public interface AcceptFriendRequestDataAccessInterface {
  /**
   * Accepts the pending friendship and marks its request notification as read.
   *
   * @param notificationId the request notification
   * @param requesterId the user who sent the request
   * @param receiverId the user accepting the request
   * @return the accepted friendship ID, or null if the request was already handled
   */
  UUID acceptRequest(UUID notificationId, UUID requesterId, UUID receiverId);
}
