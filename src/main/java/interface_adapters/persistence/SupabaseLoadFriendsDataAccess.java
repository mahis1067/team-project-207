package interface_adapters.persistence;

import app_business_rules.load_friends.LoadFriendsDataAccessInterface;
import entities.users.User;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import superbase.SupabaseFriendshipDao;

/** Loads a user's friends from Supabase. */
public class SupabaseLoadFriendsDataAccess implements LoadFriendsDataAccessInterface {

  private final SupabaseFriendshipDao dao;

  /**
   * Creates the friends persistence adapter.
   *
   * @param dao the friendship DAO
   */
  public SupabaseLoadFriendsDataAccess(SupabaseFriendshipDao dao) {
    this.dao = dao;
  }

  @Override
  public List<User> findFriends(UUID userId) {
    try {
      return dao.findFriends(userId);
    } catch (SQLException exception) {
      throw new IllegalStateException("Unable to load friends.", exception);
    }
  }
}
