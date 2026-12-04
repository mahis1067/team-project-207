package superbase;

import app_business_rules.notifications.NotificationEventGateway;
import entities.expenses.Expense;
import entities.users.CurrencyType;
import entities.users.User;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persists application notification events through Supabase.
 *
 * <p>Payload fields follow the notification entity and factory contract for persisted notification
 * records.
 */
public class SupabaseNotificationEventGateway implements NotificationEventGateway {

  @FunctionalInterface
  interface NotificationSink {
    void send(UUID senderId, UUID receiverId, String type, String payload) throws SQLException;
  }

  @FunctionalInterface
  interface UsernameLookup {
    Optional<String> findUsername(UUID userId) throws SQLException;
  }

  private final NotificationSink sink;
  private final UsernameLookup usernameLookup;

  /**
   * Creates the production database gateway.
   *
   * @param source PostgreSQL connection provider
   */
  public SupabaseNotificationEventGateway(PostgresDataSource source) {
    this(new SupabaseNotificationDao(source)::send, new SupabaseUserDao(source)::findUsernameById);
  }

  /** Creates a gateway with injectable persistence and username lookup. */
  SupabaseNotificationEventGateway(NotificationSink sink, UsernameLookup usernameLookup) {
    this.sink = java.util.Objects.requireNonNull(sink);
    this.usernameLookup = java.util.Objects.requireNonNull(usernameLookup);
  }

  @Override
  public void friendRequestSent(UUID senderId, UUID receiverId) {
    validateUsers(senderId, receiverId);
    publish(senderId, receiverId, "NEW_FRIEND_REQUEST", friendRequestPayload(senderId));
  }

  @Override
  public void friendRequestDenied(UUID senderId, UUID receiverId) {
    validateUsers(senderId, receiverId);
    publish(senderId, receiverId, "FRIEND_REQUEST_DENIED", friendRequestPayload(senderId));
  }

  @Override
  public void expenseAdded(Expense expense) {
    if (expense == null || expense.getExpenseId() == null || expense.getPayer() == null) {
      throw new IllegalArgumentException("Expense and payer are required.");
    }

    UUID payerId = expense.getPayer().getUserId();
    if (payerId == null || !Double.isFinite(expense.getAmount())) {
      throw new IllegalArgumentException("Invalid expense notification data.");
    }

    List<User> participants = expense.getParticipants();
    if (participants.size() != 2) {
      throw new IllegalArgumentException("One-to-one expense requires two participants.");
    }

    UUID receiverId = null;
    boolean payerPresent = false;
    for (User participant : participants) {
      if (participant == null || participant.getUserId() == null) {
        throw new IllegalArgumentException("Invalid expense participant.");
      }
      UUID participantId = participant.getUserId();
      if (participantId.equals(payerId)) {
        payerPresent = true;
      } else {
        if (receiverId != null) {
          throw new IllegalArgumentException("Expense must have one other participant.");
        }
        receiverId = participantId;
      }
    }

    if (!payerPresent || receiverId == null) {
      throw new IllegalArgumentException("Expense must include payer and one other participant.");
    }

    String payload =
        "{"
            + "\"senderUsername\":"
            + jsonString(expense.getPayer().getUsername())
            + ",\"expenseId\":"
            + jsonString(expense.getExpenseId().toString())
            + ",\"expenseName\":"
            + jsonString(expense.getDescription())
            + ",\"amount\":"
            + Double.toString(expense.getAmount())
            + ",\"payerId\":"
            + jsonString(payerId.toString())
            + ",\"otherParticipantId\":"
            + jsonString(receiverId.toString())
            + ",\"senderCurrency\":"
            + jsonString(expense.getPayer().getCurrencyType().getCode())
            + ",\"expenseStatus\":\"pending\""
            + "}";

    publish(payerId, receiverId, "NEW_EXPENSE_ADDED", payload);
  }

  public void expenseConfirmed(
      UUID senderId, UUID receiverId, UUID expenseId, String expenseName) {
    publishExpenseAction(senderId, receiverId, expenseId, expenseName, null, null,
        "EXPENSE_CONFIRMED");
  }

  public void expenseDenied(
      UUID senderId, UUID receiverId, UUID expenseId, String expenseName) {
    publishExpenseAction(senderId, receiverId, expenseId, expenseName, null, null,
        "EXPENSE_DENIED");
  }

  public void expensePaid(
      UUID senderId, UUID receiverId, UUID expenseId, String expenseName, double amount,
      CurrencyType senderCurrency) {
    if (!Double.isFinite(amount) || amount <= 0 || senderCurrency == null) {
      throw new IllegalArgumentException("Invalid paid expense notification data.");
    }
    publishExpenseAction(senderId, receiverId, expenseId, expenseName, amount, senderCurrency,
        "EXPENSE_PAID");
  }

  private void publishExpenseAction(
      UUID senderId, UUID receiverId, UUID expenseId, String expenseName, Double amount,
      CurrencyType senderCurrency, String type) {
    validateUsers(senderId, receiverId);
    if (expenseId == null || expenseName == null || expenseName.isBlank()) {
      throw new IllegalArgumentException("Expense notification details are required.");
    }
    publish(senderId, receiverId, type,
        expenseActionPayload(senderId, expenseId, expenseName, amount, senderCurrency));
  }

  private String expenseActionPayload(
      UUID senderId, UUID expenseId, String expenseName, Double amount,
      CurrencyType senderCurrency) {
    try {
      String username = usernameLookup.findUsername(senderId)
          .filter(value -> !value.isBlank())
          .orElseThrow(() -> new IllegalStateException("Notification sender username not found."));
      String payload = "{\"senderUsername\":" + jsonString(username)
          + ",\"expenseId\":" + jsonString(expenseId.toString())
          + ",\"expenseName\":" + jsonString(expenseName);
      if (amount != null) {
        payload += ",\"amount\":" + Double.toString(amount)
            + ",\"senderCurrency\":" + jsonString(senderCurrency.getCode());
      }
      return payload + "}";
    } catch (SQLException exception) {
      throw new IllegalStateException("Unable to resolve notification sender username.", exception);
    }
  }

  private String friendRequestPayload(UUID senderId) {
    try {
      String username =
          usernameLookup
              .findUsername(senderId)
              .filter(value -> !value.isBlank())
              .orElseThrow(
                  () -> new IllegalStateException("Notification sender username not found."));

      return "{\"senderUsername\":"
          + jsonString(username)
          + ",\"senderId\":"
          + jsonString(senderId.toString())
          + "}";
    } catch (SQLException exception) {
      throw new IllegalStateException("Unable to resolve notification sender username.", exception);
    }
  }

  private static void validateUsers(UUID senderId, UUID receiverId) {
    if (senderId == null || receiverId == null || senderId.equals(receiverId)) {
      throw new IllegalArgumentException("Notification requires two different users.");
    }
  }

  private void publish(UUID senderId, UUID receiverId, String type, String payload) {
    validateUsers(senderId, receiverId);

    try {
      sink.send(senderId, receiverId, type, payload);
    } catch (SQLException exception) {
      throw new IllegalStateException("Unable to persist notification.", exception);
    }
  }

  /** Escapes a Java string for inclusion in a JSON value. */
  private static String jsonString(String value) {
    if (value == null) {
      return "null";
    }

    StringBuilder result = new StringBuilder("\"");
    for (int i = 0; i < value.length(); i++) {
      char ch = value.charAt(i);
      switch (ch) {
        case '"' -> result.append("\\\"");
        case '\\' -> result.append("\\\\");
        case '\n' -> result.append("\\n");
        case '\r' -> result.append("\\r");
        case '\t' -> result.append("\\t");
        default -> {
          if (ch < 0x20) {
            result.append(String.format("\\u%04x", (int) ch));
          } else {
            result.append(ch);
          }
        }
      }
    }
    return result.append('"').toString();
  }
}
