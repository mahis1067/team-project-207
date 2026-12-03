package entities.notifications;

/** Represents the kind of event a notification tells a user about. */
public enum NotificationType {
  NEW_FRIEND_REQUEST,
  FRIEND_REQUEST_DENIED,
  NEW_EXPENSE_ADDED,
  EXPENSE_CONFIRMED,
  EXPENSE_DENIED,
  EXPENSE_PAID
}
