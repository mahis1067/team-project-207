package app_business_rules.load_friends;

/** Accepts requests for loading the logged-in user's friends. */
public interface LoadFriendsInputBoundary {

  /** Loads the friends of the logged-in user. */
  void execute();
}
