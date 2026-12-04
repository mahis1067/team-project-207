package interface_adapters.load_friends;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Stores the friends the add expense screen shows. */
public class LoadFriendsViewModel {

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);
  private List<UUID> friendIds = new ArrayList<>();
  private List<String> friendNames = new ArrayList<>();
  private List<String> friendDisplayNames = new ArrayList<>();
  private String errorMessage;

  /**
   * Returns the IDs of the loaded friends.
   *
   * @return the friend IDs
   */
  public List<UUID> getFriendIds() {
    return friendIds;
  }

  /**
   * Returns the usernames of the loaded friends.
   *
   * @return the friend usernames
   */
  public List<String> getFriendNames() {
    return friendNames;
  }

  /** Returns first names for friend-facing UI, aligned with the friend IDs. */
  public List<String> getFriendDisplayNames() {
    return friendDisplayNames;
  }

  /**
   * Returns the failure message.
   *
   * @return the failure message, or null if loading worked
   */
  public String getErrorMessage() {
    return errorMessage;
  }

  /**
   * Registers a listener that is told when the friends change.
   *
   * @param listener the listener to add
   */
  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }

  /**
   * Saves the loaded friends.
   *
   * @param newFriendIds the IDs of the friends
   * @param newFriendNames the usernames of the friends
   * @param newErrorMessage the failure message, or null if loading worked
   */
  public void setFriends(List<UUID> newFriendIds, List<String> newFriendNames,
      String newErrorMessage) {
    setFriends(newFriendIds, newFriendNames, newFriendNames, newErrorMessage);
  }

  /**
   * Saves the loaded friends and their UI display names.
   *
   * @param newFriendIds the IDs of the friends
   * @param newFriendNames the usernames of the friends
   * @param newFriendDisplayNames the first names shown in the UI
   * @param newErrorMessage the failure message, or null if loading worked
   */
  public void setFriends(List<UUID> newFriendIds, List<String> newFriendNames,
      List<String> newFriendDisplayNames, String newErrorMessage) {
    friendIds = newFriendIds;
    friendNames = newFriendNames;
    friendDisplayNames = newFriendDisplayNames;
    errorMessage = newErrorMessage;
  }

  /** Tells the view that the friends have changed. */
  public void firePropertyChanged() {
    support.firePropertyChange("friends", null, friendNames);
  }
}
