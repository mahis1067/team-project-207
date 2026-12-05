package entities.notifications;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Tells a user that another user sent them a friend request. */
public class NotifNewFriendRequest extends Notification {

  private final String senderUsername;

  /**
   * Creates a new friend request notification.
   *
   * @param id             the unique identifier of this notification
   * @param senderId       the user who sent the friend request
   * @param receiverId     the user who received the friend request
   * @param read           whether the receiver has read the notification
   * @param createdAt      when the notification was created
   * @param senderUsername the username of the user who sent the request
   */
  public NotifNewFriendRequest(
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
   * Returns the username of the user who sent the request.
   *
   * @return the sender's username
   */
  public String getSenderUsername() {
    return senderUsername;
  }

  @Override
  public NotificationType getType() {
    return NotificationType.NEW_FRIEND_REQUEST;
  }

  @Override
  public String getMessage() {
    return senderUsername + " sent you a friend request.";
  }

  @Override
  public Map<String, Object> getPayload() {
    Map<String, Object> payload = new HashMap<>();
    payload.put(SENDER_USERNAME_KEY, senderUsername);
    return payload;
  }
}
