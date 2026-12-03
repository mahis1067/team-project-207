package interface_adapters.load_notifications;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Stores the notification presentation state. */
public final class LoadNotificationsViewModel {

  /** Property fired when notification presentation state changes. */
  public static final String STATE = "state";

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);

  private UUID receiverId;
  private List<NotificationItem> notifications = List.of();
  private String errorMessage;
  private boolean successful;

  /**
   * Updates the model after successful loading.
   *
   * @param receiverId the authenticated receiver
   * @param notifications the presentation items
   */
  public void setSuccess(UUID receiverId, List<NotificationItem> notifications) {
    UUID validatedReceiver = Objects.requireNonNull(receiverId);
    List<NotificationItem> snapshot = List.copyOf(notifications);

    this.receiverId = validatedReceiver;
    this.notifications = snapshot;
    errorMessage = null;
    successful = true;
    fireStateChanged();
  }

  /**
   * Clears previous data and records a loading failure.
   *
   * @param message the error message
   */
  public void setError(String message) {
    String validatedMessage = Objects.requireNonNull(message);
    receiverId = null;
    notifications = List.of();
    errorMessage = validatedMessage;
    successful = false;
    fireStateChanged();
  }

  /** Removes all notification state. */
  public void clear() {
    receiverId = null;
    notifications = List.of();
    errorMessage = null;
    successful = false;
    fireStateChanged();
  }

  /**
   * Registers a presentation state listener.
   *
   * @param listener the listener
   */
  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }

  /**
   * Removes a presentation state listener.
   *
   * @param listener the listener
   */
  public void removePropertyChangeListener(PropertyChangeListener listener) {
    support.removePropertyChangeListener(listener);
  }

  /**
   * Returns the receiver associated with the loaded data.
   *
   * @return the receiver associated with the loaded data
   */
  public UUID getReceiverId() {
    return receiverId;
  }

  /**
   * Returns the current notification items.
   *
   * @return an unmodifiable list of notification items
   */
  public List<NotificationItem> getNotifications() {
    return notifications;
  }

  /**
   * Returns the latest notification loading error.
   *
   * @return the latest loading error, or null
   */
  public String getErrorMessage() {
    return errorMessage;
  }

  /**
   * Reports whether notification loading succeeded.
   *
   * @return whether loading succeeded
   */
  public boolean isSuccessful() {
    return successful;
  }

  private void fireStateChanged() {
    support.firePropertyChange(STATE, null, this);
  }
}
