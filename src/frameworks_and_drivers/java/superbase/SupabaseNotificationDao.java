package superbase;

import entities.notifications.Notification;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Sends and reads notifications between users. */
public class SupabaseNotificationDao {
  private final PostgresDataSource source;

  /**
   * Creates a notification DAO.
   *
   * @param source the database connection provider
   */
  public SupabaseNotificationDao(PostgresDataSource source) {
    this.source = source;
  }

  /** A row of the notifications table. */
  public record NotificationRow(
          UUID id,
          UUID senderId,
          String type,
          String payload,
          UUID receiverId,
          boolean read,
          Instant createdAt,
          String senderDisplayName) {
    public NotificationRow(
            UUID id, UUID senderId, String type, String payload, UUID receiverId,
            boolean read, Instant createdAt) {
      this(id, senderId, type, payload, receiverId, read, createdAt, null);
    }
  }

  /**
   * Sends a notification to another user.
   *
   * @param senderId sender id (may be null for system messages)
   * @param receiverId receiver id
   * @param type notification type, e.g. FRIEND_REQUEST
   * @param payloadJson a JSON string such as {"expenseId":"..."}
   * @throws SQLException on database error
   */
  public void send(UUID senderId, UUID receiverId, String type, String payloadJson)
          throws SQLException {
    String sql =
            "insert into notifications (sender_id, receiver_id, type, payload) "
                    + "values (?, ?, ?, ?::jsonb)";
    try (Connection c = source.getConnection();
         PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setObject(1, senderId);
      ps.setObject(2, receiverId);
      ps.setString(3, type);
      ps.setString(4, payloadJson);
      ps.executeUpdate();
    }
  }

  /**
   * Loads unread notification records for the receiver.
   *
   * @param receiverId the user whose inbox to read
   * @return unread notifications, oldest first
   * @throws SQLException on database error
   */
  public List<NotificationRow> getUnread(UUID receiverId) throws SQLException {
    String sql =
            "select n.id, n.sender_id, n.receiver_id, n.type, "
                    + "(case when e.id is null then n.payload else n.payload || jsonb_build_object("
                    + "'amount', case when e.amount_is_owed then e.amount else e.amount / 2 end, "
                    + "'expenseName', e.description) end)::text as payload, n.is_read, n.created_at, "
                    + "nullif(trim(concat_ws(' ', u.first_name, u.last_name)), '') "
                    + "as sender_display_name "
                    + "from notifications n left join users u on u.id = n.sender_id "
                    + "left join expenses e on n.type = 'NEW_EXPENSE_ADDED' "
                    + "and e.id::text = n.payload->>'expenseId' and e.paid_by = n.sender_id "
                    + "and e.other_participant_id = n.receiver_id "
                    + "where n.receiver_id = ? and n.is_read = false "
                    + "order by n.created_at, n.id";
    List<NotificationRow> rows = new ArrayList<>();
    try (Connection c = source.getConnection();
         PreparedStatement ps = c.prepareStatement(sql)) {
      ps.setObject(1, receiverId);
      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          rows.add(
                  new NotificationRow(
                          rs.getObject("id", UUID.class),
                          rs.getObject("sender_id", UUID.class),
                          rs.getString("type"),
                          rs.getString("payload"),
                          rs.getObject("receiver_id", UUID.class),
                          rs.getBoolean("is_read"),
                          rs.getTimestamp("created_at").toInstant(),
                          rs.getString("sender_display_name")));
        }
      }
    }
    return rows;
  }

  /**
   * Loads unread notifications as domain entities, oldest first.
   *
   * @param receiverId the user whose inbox to read
   * @return unread notification entities in database query order
   * @throws SQLException on database error
   * @throws IllegalArgumentException if a stored notification is invalid
   */
  public List<Notification> getUnreadNotifications(UUID receiverId) throws SQLException {
    java.util.Objects.requireNonNull(receiverId, "receiverId");

    List<Notification> notifications = new ArrayList<>();

    for (NotificationRow row : getUnread(receiverId)) {
      notifications.add(NotificationRowMapper.toEntity(row));
    }

    return notifications;
  }

  /**
   * Marks a notification read only for its intended receiver.
   *
   * @param notificationId the notification to mark as read
   * @param receiverId the authorized receiving user
   * @return true if one unread notification was updated
   * @throws SQLException on database error
   */
  public boolean markRead(UUID notificationId, UUID receiverId) throws SQLException {
    java.util.Objects.requireNonNull(notificationId, "notificationId");
    java.util.Objects.requireNonNull(receiverId, "receiverId");
    try (Connection c = source.getConnection();
         PreparedStatement ps =
                 c.prepareStatement(
                         "update notifications set is_read = true "
                                 + "where id = ? and receiver_id = ? "
                                 + "and is_read = false")) {
      ps.setObject(1, notificationId);
      ps.setObject(2, receiverId);
      return ps.executeUpdate() == 1;
    }
  }
}
