package interface_adapters.load_friends;

import app_business_rules.load_friends.LoadFriendsOutputBoundary;
import app_business_rules.load_friends.LoadFriendsOutputData;
import java.util.ArrayList;

/** Updates the view model after loading the user's friends. */
public class LoadFriendsPresenter implements LoadFriendsOutputBoundary {

  private final LoadFriendsViewModel viewModel;

  /**
   * Creates the load friends presenter.
   *
   * @param viewModel the view model that receives the result
   */
  public LoadFriendsPresenter(LoadFriendsViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareSuccessView(LoadFriendsOutputData output) {
    viewModel.setFriends(output.getFriendIds(), output.getFriendNames(),
        output.getFriendDisplayNames(), null);
    viewModel.firePropertyChanged();
  }

  @Override
  public void prepareFailView(String message) {
    viewModel.setFriends(new ArrayList<>(), new ArrayList<>(), message);
    viewModel.firePropertyChanged();
  }
}
