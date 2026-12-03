package superbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import entities.users.User;
import interface_adapters.persistence.SupabaseLoadFriendsDataAccess;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Tests loading a user's friends with a local database. */
class SupabaseFriendshipFindFriendsTest {

  /**
   * Tests that only accepted friendships are loaded
   *
   * @throws SQLException if the JDBC operations fail
   */
  @Test
  void findsAcceptedFriendsInBothDirections() throws SQLException {
    PostgresDataSource source = new TestDataSource();
    UUID me = UUID.randomUUID();
    UUID sentByMe = UUID.randomUUID();
    UUID sentToMe = UUID.randomUUID();
    UUID stillPending = UUID.randomUUID();
    UUID stranger = UUID.randomUUID();
    try (Connection fixture = source.getConnection();
         Statement setup = fixture.createStatement()) {
      setup.execute("create table users (id uuid primary key, username text, "
              + "first_name text, last_name text)");
      setup.execute("create table friendships (id uuid primary key, "
              + "requested_by uuid references users, sent_to uuid references users, "
              + "status varchar(20) not null)");
      insertUser(fixture, me, "me");
      insertUser(fixture, sentByMe, "zara");
      insertUser(fixture, sentToMe, "adam");
      insertUser(fixture, stillPending, "pending");
      insertUser(fixture, stranger, "stranger");
      insertFriendship(fixture, me, sentByMe, "ADDED");
      insertFriendship(fixture, sentToMe, me, "ADDED");
      insertFriendship(fixture, me, stillPending, "PENDING");

      List<User> friends = new SupabaseFriendshipDao(source).findFriends(me);

      assertEquals(2, friends.size());
      assertEquals(sentToMe, friends.get(0).getUserId());
      assertEquals("adam", friends.get(0).getUsername());
      assertEquals(sentByMe, friends.get(1).getUserId());
      assertEquals("zara", friends.get(1).getUsername());

      assertTrue(new SupabaseFriendshipDao(source).findFriends(stranger).isEmpty());
    }
  }

  /** Tests that a database failure is reported to the use case. */
  @Test
  void connectionFailureBecomesIllegalState() {
    SupabaseLoadFriendsDataAccess dataAccess =
        new SupabaseLoadFriendsDataAccess(new SupabaseFriendshipDao(new UnavailableDataSource()));
    try {
      dataAccess.findFriends(UUID.randomUUID());
      fail("Loading friends should fail when the connection is unavailable.");
    } catch (IllegalStateException exception) {
      assertEquals("Unable to load friends.", exception.getMessage());
    }
  }

  private void insertUser(Connection connection, UUID userId, String username)
          throws SQLException {
    String sql = "insert into users values (?, ?, 'Test', 'User')";
    try (PreparedStatement insert = connection.prepareStatement(sql)) {
      insert.setObject(1, userId);
      insert.setString(2, username);
      insert.executeUpdate();
    }
  }

  private void insertFriendship(Connection connection, UUID requestedBy, UUID sentTo,
                                String status) throws SQLException {
    String sql = "insert into friendships values (?, ?, ?, ?)";
    try (PreparedStatement insert = connection.prepareStatement(sql)) {
      insert.setObject(1, UUID.randomUUID());
      insert.setObject(2, requestedBy);
      insert.setObject(3, sentTo);
      insert.setString(4, status);
      insert.executeUpdate();
    }
  }

  /** Tests a connection failure. */
  private static class UnavailableDataSource extends PostgresDataSource {
    @Override
    public Connection getConnection() throws SQLException {
      throw new SQLException("Test connection unavailable.");
    }
  }

  /** Opens connections to the local database for one test. */
  private static class TestDataSource extends PostgresDataSource {
    private final String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL";

    @Override
    public Connection getConnection() throws SQLException {
      return DriverManager.getConnection(url);
    }
  }
}
