package app_business_rules.load_friends;

/** Presents the result of loading the user's friends. */
public interface LoadFriendsOutputBoundary {

  /**
   * Presents the loaded friends.
   *
   * @param output the friends that were found
   */
  void prepareSuccessView(LoadFriendsOutputData output);

  /**
   * Presents the failure message.
   *
   * @param message the reason the request failed
   */
  void prepareFailView(String message);
}
