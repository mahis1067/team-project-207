package superbase;

import app_buisness_rules.friend_requests.DenyFriendRequestDataAccessInterface;
import entities.users.Friendship;
import entities.users.FriendshipFactory;
import entities.users.User;
import entities.users.UserFactory;
import java.sql.SQLException;
import java.util.Collections;
import java.util.UUID;

/** Supabase data-access implementation for denying friend requests. */
public class SupabaseDenyFriendRequestDataAccess implements DenyFriendRequestDataAccessInterface {
  private final SupabaseFriendshipDao friendshipDao;
  private final SupabaseNotificationDao notificationDao;

  /**
   * Creates the data-access implementation.
   *
   * @param source database connection provider
   */
  public SupabaseDenyFriendRequestDataAccess(PostgresDataSource source) {
    friendshipDao = new SupabaseFriendshipDao(source);
    notificationDao = new SupabaseNotificationDao(source);
  }

  @Override
  public Friendship getFriendship(UUID userId, UUID requesterId) {
    try {
      String status = friendshipDao.getStatusByUsers(userId, requesterId);
      if (status == null) {
        return null;
      }
      User requester = UserFactory.create(requesterId, "", "", "", "", Collections.emptyList());
      User receiver = UserFactory.create(userId, "", "", "", "", Collections.emptyList());
      return FriendshipFactory.create(
          requester, receiver, SupabaseFriendshipStatusMapper.toDomainStatus(status), null);
    } catch (SQLException exception) {
      throw new FriendRequestDatabaseException("Unable to find friend request.", exception);
    }
  }

  @Override
  public boolean deleteFriendship(UUID userId, UUID requesterId) {
    try {
      return friendshipDao.deny(userId, requesterId);
    } catch (SQLException exception) {
      throw new FriendRequestDatabaseException("Unable to deny friend request.", exception);
    }
  }

  @Override
  public boolean markRequestNotificationRead(UUID notificationId, UUID receiverId) {
    try {
      return notificationDao.markRead(notificationId, receiverId);
    } catch (SQLException exception) {
      throw new FriendRequestDatabaseException("Unable to mark friend request read.", exception);
    }
  }

  /** Wraps database failures with a use-case-level runtime exception. */
  public static class FriendRequestDatabaseException extends RuntimeException {
    /**
     * Creates the exception.
     *
     * @param message failure message
     * @param cause database error
     */
    public FriendRequestDatabaseException(String message, SQLException cause) {
      super(message, cause);
    }
  }
}
