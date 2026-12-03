package app_business_rules.load_friends;

import entities.users.User;
import java.util.List;
import java.util.UUID;

/** Provides the stored information needed for loading a user's friends. */
public interface LoadFriendsDataAccessInterface {

  /**
   * Finds every user who has accepted a friendship with the given user.
   *
   * @param userId the user whose friends are loaded
   * @return the user's friends, or an empty list if they have none
   */
  List<User> findFriends(UUID userId);
}
