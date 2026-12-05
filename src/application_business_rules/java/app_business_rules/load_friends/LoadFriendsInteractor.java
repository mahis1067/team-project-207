package app_business_rules.load_friends;

import app_business_rules.logout.SessionState;
import entities.users.User;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Handles loading the logged-in user's friends. */
public class LoadFriendsInteractor implements LoadFriendsInputBoundary {

  private final LoadFriendsDataAccessInterface dataAccess;
  private final SessionState session;
  private final LoadFriendsOutputBoundary presenter;

  /**
   * Creates the load friends interactor.
   *
   * @param dataAccess access to stored friendships
   * @param session the current login session
   * @param presenter receives the result of the request
   */
  public LoadFriendsInteractor(
      LoadFriendsDataAccessInterface dataAccess,
      SessionState session,
      LoadFriendsOutputBoundary presenter) {
    this.dataAccess = dataAccess;
    this.session = session;
    this.presenter = presenter;
  }

  @Override
  public void execute() {
    UUID userId = session.getCurrentUserId();
    if (userId == null) {
      presenter.prepareFailView("Sign in to see your friends.");
      return;
    }
    List<User> friends;
    try {
      friends = dataAccess.findFriends(userId);
    } catch (IllegalStateException exception) {
      presenter.prepareFailView("Unable to load your friends.");
      return;
    }
    List<UUID> friendIds = new ArrayList<>();
    List<String> friendNames = new ArrayList<>();
    List<String> friendDisplayNames = new ArrayList<>();
    for (User friend : friends) {
      friendIds.add(friend.getUserId());
      friendNames.add(friend.getUsername());
      friendDisplayNames.add(friend.getFullName());
    }
    presenter.prepareSuccessView(
        new LoadFriendsOutputData(friendIds, friendNames, friendDisplayNames));
  }
}
