package interface_adapters.load_friends;

import app_business_rules.load_friends.LoadFriendsInputBoundary;

/** Passes requests for loading the user's friends to the use case. */
public class LoadFriendsController {

  private final LoadFriendsInputBoundary interactor;

  /**
   * Creates the load friends controller.
   *
   * @param interactor the use case that handles the request
   */
  public LoadFriendsController(LoadFriendsInputBoundary interactor) {
    this.interactor = interactor;
  }

  /** Loads the friends of the logged-in user. */
  public void execute() {
    interactor.execute();
  }
}
