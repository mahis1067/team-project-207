package app_business_rules.load_friends;

import java.util.List;
import java.util.UUID;

/** The friends found for the logged-in user. */
public class LoadFriendsOutputData {

  private final List<UUID> friendIds;
  private final List<String> friendNames;

  /**
   * Creates the output data. The two lists are in the same order, so the
   * name at each position belongs to the ID at the same position.
   *
   * @param friendIds the IDs of the user's friends
   * @param friendNames the usernames of the user's friends
   */
  public LoadFriendsOutputData(List<UUID> friendIds, List<String> friendNames) {
    this.friendIds = friendIds;
    this.friendNames = friendNames;
  }

  /**
   * Returns the IDs of the user's friends.
   *
   * @return the friend IDs
   */
  public List<UUID> getFriendIds() {
    return friendIds;
  }

  /**
   * Returns the usernames of the user's friends.
   *
   * @return the friend usernames
   */
  public List<String> getFriendNames() {
    return friendNames;
  }
}
