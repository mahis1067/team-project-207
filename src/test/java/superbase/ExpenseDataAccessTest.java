package superbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import app_business_rules.individual_expenses.AddIndExpenseInteractor;
import entities.users.User;
import interface_adapters.individual_expenses.AddIndExpenseController;
import interface_adapters.individual_expenses.AddIndExpensePresenter;
import interface_adapters.individual_expenses.AddIndExpenseViewModel;
import interface_adapters.session.InMemorySessionState;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/** Tests expense persistence without using the application's database configuration. */
class ExpenseDataAccessTest {

  /** Tests that persistence errors reach the view without exposing connection details. */
  @Test
  void connectionFailureReachesPresenter() {
    PostgresDataSource unavailable = new UnavailableDataSource();
    ExpenseDataAccess dataAccess = new ExpenseDataAccess(unavailable);
    AddIndExpenseViewModel viewModel = new AddIndExpenseViewModel();
    UUID payerId = UUID.randomUUID();
    InMemorySessionState session = new InMemorySessionState();
    session.setCurrentUserId(payerId);
    AddIndExpensePresenter presenter = new AddIndExpensePresenter(viewModel);
    AddIndExpenseInteractor interactor =
            new AddIndExpenseInteractor(dataAccess, session, presenter);
    AddIndExpenseController controller = new AddIndExpenseController(interactor);
    controller.execute(List.of(UUID.randomUUID()), "Tea", 3);

    assertTrue(viewModel.getState().expenseIds().isEmpty());
    assertEquals("Unable to save the expense.", viewModel.getState().errorMessage());
    try {
      dataAccess.removeExpense(UUID.randomUUID(), payerId);
      fail("Removing an expense should fail when the connection is unavailable.");
    } catch (IllegalStateException exception) {
      assertEquals("Unable to remove the expense.", exception.getMessage());
    }

    try {
      dataAccess.updateExpense(UUID.randomUUID(), payerId, "Tea", 3);
      fail("Updating an expense should fail when the connection is unavailable.");
    } catch (IllegalStateException exception) {
      assertEquals("Unable to update the expense.", exception.getMessage());
    }
  }

  /**
   * Tests creation, ownership checks, updates and removal using a private in-memory fixture.
   * Add H2 to the test classpath to run this case.
   *
   * @throws SQLException if the JDBC operations fail
   */
  @Test
  void payerCanChangeAndRemoveSharedExpense() throws SQLException {
    try {
      Class.forName("org.h2.Driver");
    } catch (ClassNotFoundException exception) {
      Assumptions.abort("H2 is required for the in-memory SQL fixture.");
    }
    PostgresDataSource source = new TestDataSource();
    UUID payerId = UUID.randomUUID();
    UUID other = UUID.randomUUID();
    try (Connection fixture = source.getConnection();
         Statement setup = fixture.createStatement()) {
      setup.execute("create table users (id uuid primary key, username text, "
              + "first_name text, last_name text, currency varchar(3) default 'USD')");
      setup.execute("create table expenses (id uuid primary key, description text not null, "
              + "amount numeric(12,2) not null, created_at timestamp with time zone not null, "
              + "paid_by uuid references users, "
              + "other_participant_id uuid references users, status text not null, amount_is_owed boolean)");
      setup.execute("create table notifications (id uuid primary key, payload text not null)");
      insertUser(fixture, payerId, "payer");
      insertUser(fixture, other, "other");

      ExpenseDataAccess dataAccess = new ExpenseDataAccess(source);
      User payer = dataAccess.findUser(payerId);
      assertEquals("payer", payer.getUsername());
      assertNull(dataAccess.findUser(UUID.randomUUID()));
      AddIndExpenseViewModel viewModel = new AddIndExpenseViewModel();
      InMemorySessionState session = new InMemorySessionState();
      session.setCurrentUserId(payerId);
      AddIndExpensePresenter presenter = new AddIndExpensePresenter(viewModel);
      AddIndExpenseInteractor interactor =
              new AddIndExpenseInteractor(dataAccess, session, presenter);
      AddIndExpenseController controller = new AddIndExpenseController(interactor);
      controller.execute(List.of(other), "Tea", 3.10);
      UUID expenseId = viewModel.getState().expenseIds().get(0);
      assertNotNull(expenseId, viewModel.getState().errorMessage());

      assertFalse(dataAccess.updateExpense(expenseId, other, "Lunch", 4.15));
      assertFalse(dataAccess.removeExpense(expenseId, other));
      assertTrue(dataAccess.updateExpense(expenseId, payerId, "Lunch", 4.15));
      try (ResultSet result = setup.executeQuery("select * from expenses")) {
        assertTrue(result.next());
        assertEquals(expenseId, result.getObject("id", UUID.class));
        assertEquals(other, result.getObject("other_participant_id", UUID.class));
        assertEquals(payerId, result.getObject("paid_by", UUID.class));
        assertEquals("pending", result.getString("status"));
        assertEquals("Lunch", result.getString("description"));
        assertEquals("4.15", result.getBigDecimal("amount").toPlainString());
        assertNotNull(result.getObject("created_at"));
        assertFalse(result.next());
      }
      try (PreparedStatement notification = fixture.prepareStatement(
              "insert into notifications values (?, ?)")) {
        notification.setObject(1, UUID.randomUUID());
        notification.setString(2, "{\"expenseId\":\"" + expenseId + "\"}");
        notification.executeUpdate();
      }
      assertTrue(dataAccess.removeExpense(expenseId, payerId));
      try (ResultSet result = setup.executeQuery("select * from notifications")) {
        assertFalse(result.next());
      }
      assertFalse(dataAccess.removeExpense(expenseId, payerId));
      assertFalse(dataAccess.updateExpense(expenseId, payerId, "Tea", 3.10));
    }
  }

  /** Persists one one-to-one expense for each selected friend. */
  @Test
  void savesEachFriendShareAsAnExpenseRow() throws SQLException {
    try {
      Class.forName("org.h2.Driver");
    } catch (ClassNotFoundException exception) {
      Assumptions.abort("H2 is required for the in-memory SQL fixture.");
    }
    PostgresDataSource source = new TestDataSource();
    UUID payerId = UUID.randomUUID();
    UUID firstFriendId = UUID.randomUUID();
    UUID secondFriendId = UUID.randomUUID();
    UUID pendingFriendId = UUID.randomUUID();
    try (Connection fixture = source.getConnection();
         Statement setup = fixture.createStatement()) {
      setup.execute("create table users (id uuid primary key, username text, "
              + "first_name text, last_name text, currency varchar(3) default 'USD')");
      setup.execute("create table friendships (id uuid primary key, "
              + "requested_by uuid references users, sent_to uuid references users, "
              + "status varchar(20) not null)");
      setup.execute("create table expenses (id uuid primary key, description text not null, "
              + "amount numeric(12,2) not null, created_at timestamp with time zone not null, "
              + "paid_by uuid references users, "
              + "other_participant_id uuid references users, status text not null, amount_is_owed boolean)");
      insertUser(fixture, payerId, "payer");
      insertUser(fixture, firstFriendId, "first");
      insertUser(fixture, secondFriendId, "second");
      insertUser(fixture, pendingFriendId, "pending");
      insertFriendship(fixture, payerId, firstFriendId, "ADDED");
      insertFriendship(fixture, secondFriendId, payerId, "ADDED");
      insertFriendship(fixture, payerId, pendingFriendId, "PENDING");

      ExpenseDataAccess dataAccess = new ExpenseDataAccess(source);
      List<UUID> friendIds =
              new SupabaseFriendshipDao(source).findFriends(payerId).stream()
                      .map(User::getUserId)
                      .toList();
      assertEquals(Set.of(firstFriendId, secondFriendId), new HashSet<>(friendIds));
      AddIndExpenseViewModel viewModel = new AddIndExpenseViewModel();
      InMemorySessionState session = new InMemorySessionState();
      session.setCurrentUserId(payerId);
      AddIndExpensePresenter presenter = new AddIndExpensePresenter(viewModel);
      AddIndExpenseController controller =
              new AddIndExpenseController(
                      new AddIndExpenseInteractor(dataAccess, session, presenter));
      controller.execute(friendIds, "Dinner", 10.01);

      assertEquals(2, viewModel.getState().expenseIds().size());
      try (ResultSet result =
                   setup.executeQuery(
                           "select paid_by, other_participant_id, amount, status from expenses")) {
        BigDecimal total = BigDecimal.ZERO;
        Set<UUID> expenseFriendIds = new HashSet<>();
        int rows = 0;
        while (result.next()) {
          assertEquals(payerId, result.getObject("paid_by", UUID.class));
          assertEquals("pending", result.getString("status"));
          expenseFriendIds.add(result.getObject("other_participant_id", UUID.class));
          total = total.add(result.getBigDecimal("amount"));
          rows++;
        }
        assertEquals(2, rows);
        assertEquals(Set.of(firstFriendId, secondFriendId), expenseFriendIds);
        assertEquals(new BigDecimal("6.68"), total);
      }
    }
  }

  private void insertUser(Connection connection, UUID userId, String username) throws SQLException {
    String sql = "insert into users (id, username, first_name, last_name) "
            + "values (?, ?, 'Test', 'User')";
    try (PreparedStatement insert = connection.prepareStatement(sql)) {
      insert.setObject(1, userId);
      insert.setString(2, username);
      insert.executeUpdate();
    }
  }

  private void insertFriendship(
          Connection connection, UUID requestedBy, UUID sentTo, String status) throws SQLException {
    String sql = "insert into friendships values (?, ?, ?, ?)";
    try (PreparedStatement insert = connection.prepareStatement(sql)) {
      insert.setObject(1, UUID.randomUUID());
      insert.setObject(2, requestedBy);
      insert.setObject(3, sentTo);
      insert.setString(4, status);
      insert.executeUpdate();
    }
  }

  /** Simulates a connection failure. */
  private static class UnavailableDataSource extends PostgresDataSource {
    @Override
    public Connection getConnection() throws SQLException {
      throw new SQLException("Test connection unavailable.");
    }
  }

  /** Opens connections to the same private database for one test. */
  private static class TestDataSource extends PostgresDataSource {
    private final String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL";

    @Override
    public Connection getConnection() throws SQLException {
      return DriverManager.getConnection(url);
    }
  }
}
