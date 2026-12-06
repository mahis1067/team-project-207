package entities.notifications;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Tells a user that another user denied their friend request. */
public class NotifFriendRequestDenied extends Notification {

  private final String senderUsername;

  /**
   * Creates a denied friend request notification.
   *
   * @param id             the unique identifier of this notification
   * @param senderId       the user who denied the friend request
   * @param receiverId     the user who sent the original request
   * @param read           whether the receiver has read the notification
   * @param createdAt      when the notification was created
   * @param senderUsername the username of the user who denied the request
   */
  public NotifFriendRequestDenied(
      UUID id,
      UUID senderId,
      UUID receiverId,
      boolean read,
      Instant createdAt,
      String senderUsername) {
    super(id, senderId, receiverId, read, createdAt);
    this.senderUsername = senderUsername;
  }

  /**
   * Returns the username of the user who denied the request.
   *
   * @return the sender's username
   */
  public String getSenderUsername() {
    return senderUsername;
  }

  @Override
  public NotificationType getType() {
    return NotificationType.FRIEND_REQUEST_DENIED;
  }

  @Override
  public String getMessage() {
    return senderUsername + " denied your friend request.";
  }

  @Override
  public Map<String, Object> getPayload() {
    Map<String, Object> payload = new HashMap<>();
    payload.put(SENDER_USERNAME_KEY, senderUsername);
    return payload;
  }
}
