package superbase;

import entities.users.User;
import entities.users.UserFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Reads and writes friendships in the Supabase database. */
public class SupabaseFriendshipDao {
  private final PostgresDataSource source;

  /**
   * Creates a friendship DAO.
   *
   * @param source the database connection provider
   */
  public SupabaseFriendshipDao(PostgresDataSource source) {
    this.source = source;
  }

  /**
   * Creates a sent friend request.
   *
   * @param requestedBy sender id
   * @param sentTo receiver id
   * @return the friendship id
   * @throws SQLException if the pair already exists or ids are invalid
   */
  public UUID sendRequest(UUID requestedBy, UUID sentTo) throws SQLException {
    String sql =
        "insert into friendships "
            + "(requested_by, sent_to, status) values (?, ?, 'PENDING') returning id";
    try (Connection c = source.getConnection();
        PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setObject(1, requestedBy);
      ps.setObject(2, sentTo);
      try (ResultSet rs = ps.executeQuery()) {
        rs.next();
        return rs.getObject("id", UUID.class);
      }
    }
  }

  /**
   * Accepts a pending request.
   *
   * @param friendshipId the friendship id
   * @throws SQLException on database error
   */
  public void accept(UUID friendshipId) throws SQLException {
    String sql = "update friendships set status = 'ADDED', added_at = now() where id = ?";
    try (Connection c = source.getConnection();
        PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setObject(1, friendshipId);
      ps.executeUpdate();
    }
  }

  /**
   * Accepts the pending request represented by a notification.
   *
   * @param notificationId the request notification
   * @param requesterId the user who sent the request
   * @param receiverId the user accepting the request
   * @return the accepted friendship ID, or null if either row was already handled
   * @throws SQLException on database error
   */
  public UUID accept(UUID notificationId, UUID requesterId, UUID receiverId) throws SQLException {
    String updateFriendship =
        "update friendships set status = 'ADDED', added_at = now() "
            + "where requested_by = ? and sent_to = ? and status = 'PENDING'";
    String findFriendship =
        "select id from friendships "
            + "where requested_by = ? and sent_to = ? and status = 'ADDED'";
    String markNotification =
        "update notifications set is_read = true "
            + "where id = ? and sender_id = ? and receiver_id = ? "
            + "and type = 'NEW_FRIEND_REQUEST' and is_read = false";

    try (Connection connection = source.getConnection()) {
      connection.setAutoCommit(false);
      try {
        try (PreparedStatement statement = connection.prepareStatement(updateFriendship)) {
          statement.setObject(1, requesterId);
          statement.setObject(2, receiverId);
          if (statement.executeUpdate() != 1) {
            connection.rollback();
            return null;
          }
        }

        UUID friendshipId;
        try (PreparedStatement statement = connection.prepareStatement(findFriendship)) {
          statement.setObject(1, requesterId);
          statement.setObject(2, receiverId);
          try (ResultSet result = statement.executeQuery()) {
            if (!result.next()) {
              connection.rollback();
              return null;
            }
            friendshipId = result.getObject("id", UUID.class);
          }
        }

        try (PreparedStatement statement = connection.prepareStatement(markNotification)) {
          statement.setObject(1, notificationId);
          statement.setObject(2, requesterId);
          statement.setObject(3, receiverId);
          if (statement.executeUpdate() != 1) {
            connection.rollback();
            return null;
          }
        }

        connection.commit();
        return friendshipId;
      } catch (SQLException exception) {
        rollback(connection, exception);
        throw exception;
      }
    }
  }

  private static void rollback(Connection connection, SQLException original) {
    try {
      connection.rollback();
    } catch (SQLException rollbackFailure) {
      original.addSuppressed(rollbackFailure);
    }
  }

  /**
   * Deletes a pending friendship request for the two users.
   *
   * @param userId receiving user id
   * @param requesterId requesting user id
   * @return true only when one pending request was deleted
   * @throws SQLException on database error
   */
  public boolean deny(UUID userId, UUID requesterId) throws SQLException {
    String sql =
        "delete from friendships "
            + "where sent_to = ? and requested_by = ? "
            + "and status = 'PENDING'";
    try (Connection c = source.getConnection();
        PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setObject(1, userId);
      ps.setObject(2, requesterId);
      return ps.executeUpdate() == 1;
    }
  }

  /**
   * Retrieves the stored friendship status.
   *
   * @param friendshipId the friendship id
   * @return the status string stored in the database
   * @throws SQLException on database error
   */
  public String getStatus(UUID friendshipId) throws SQLException {
    try (Connection c = source.getConnection();
        PreparedStatement ps = c.prepareStatement("select status from friendships where id = ?")) {
      ps.setObject(1, friendshipId);
      try (ResultSet rs = ps.executeQuery()) {
        return rs.next() ? rs.getString("status") : null;
      }
    }
  }

  /**
   * Finds the status of a friendship request between two users.
   *
   * @param userId receiving user id
   * @param requesterId requesting user id
   * @return the stored status, or null if no request exists
   * @throws SQLException on database error
   */
  public String getStatusByUsers(UUID userId, UUID requesterId) throws SQLException {
    String sql = "select status from friendships " + "where sent_to = ? and requested_by = ?";
    try (Connection c = source.getConnection();
        PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setObject(1, userId);
      ps.setObject(2, requesterId);
      try (ResultSet rs = ps.executeQuery()) {
        return rs.next() ? rs.getString("status") : null;
      }
    }
  }

  /**
   * Finds every user who has an accepted friendship with the given user
   * (whichever of the two sent the request).
   *
   * @param userId the user whose friends are loaded
   * @return the friends, sorted by username
   * @throws SQLException on database error
   */
  public List<User> findFriends(UUID userId) throws SQLException {
    String sql =
        "select id, username, first_name, last_name from users where id in "
            + "(select sent_to from friendships where requested_by = ? and status = 'ADDED') "
            + "or id in "
            + "(select requested_by from friendships where sent_to = ? and status = 'ADDED') "
            + "order by username";
    List<User> friends = new ArrayList<>();
    try (Connection c = source.getConnection();
        PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setObject(1, userId);
      ps.setObject(2, userId);
      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          UUID friendId = rs.getObject("id", UUID.class);
          String username = rs.getString("username");
          String firstName = rs.getString("first_name");
          String lastName = rs.getString("last_name");
          friends.add(
              UserFactory.create(
                  friendId, username, null, firstName, lastName, new ArrayList<>()));
        }
      }
    }
    return friends;
  }
}
