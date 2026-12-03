package app_business_rules.load_friends;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entities.users.User;
import interface_adapters.load_friends.LoadFriendsController;
import interface_adapters.load_friends.LoadFriendsPresenter;
import interface_adapters.load_friends.LoadFriendsViewModel;
import interface_adapters.session.InMemorySessionState;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the load friends use case through its controller and presenter. */
class LoadFriendsInteractorTest {

  private final InMemorySessionState session = new InMemorySessionState();
  private final UUID userId = UUID.randomUUID();
  private final User alice =
      new User(UUID.randomUUID(), "alice", "hash", "Alice", "Test", new ArrayList<>());
  private final User bob =
      new User(UUID.randomUUID(), "bob", "hash", "Bob", "Test", new ArrayList<>());

  private final LoadFriendsViewModel viewModel = new LoadFriendsViewModel();
  private final List<User> storedFriends = new ArrayList<>();
  private boolean databaseFails;
  private UUID requestedUserId;
  private LoadFriendsController controller;

  /** Signs in the user before each request. */
  @BeforeEach
  void signIn() {
    session.setCurrentUserId(userId);
    LoadFriendsInteractor interactor =
        new LoadFriendsInteractor(
            new TestFriendsDataAccess(), session, new LoadFriendsPresenter(viewModel));
    controller = new LoadFriendsController(interactor);
  }

  /** Tests that the user's friends reach the view model in order. */
  @Test
  void loadsFriendsIntoViewModel() {
    storedFriends.add(alice);
    storedFriends.add(bob);

    controller.execute();

    assertEquals(userId, requestedUserId);
    assertEquals(2, viewModel.getFriendIds().size());
    assertEquals(alice.getUserId(), viewModel.getFriendIds().get(0));
    assertEquals(bob.getUserId(), viewModel.getFriendIds().get(1));
    assertEquals("alice", viewModel.getFriendNames().get(0));
    assertEquals("bob", viewModel.getFriendNames().get(1));
    assertNull(viewModel.getErrorMessage());
  }

  /** Tests that a user with no friends gets an empty list. */
  @Test
  void noFriendsGivesEmptyList() {
    controller.execute();

    assertTrue(viewModel.getFriendIds().isEmpty());
    assertTrue(viewModel.getFriendNames().isEmpty());
    assertNull(viewModel.getErrorMessage());
  }

  /** Tests that a signed-out user cannot load friends. */
  @Test
  void rejectsSignedOutUser() {
    session.clear();

    controller.execute();

    assertNull(requestedUserId);
    assertEquals("Sign in to see your friends.", viewModel.getErrorMessage());
    assertTrue(viewModel.getFriendIds().isEmpty());
  }

  /** Tests that a database failure shows an error. */
  @Test
  void databaseFailureShowsError() {
    databaseFails = true;

    controller.execute();

    assertEquals("Unable to load your friends.", viewModel.getErrorMessage());
    assertTrue(viewModel.getFriendIds().isEmpty());
  }

  /** Returns the stored friends from memory. */
  private class TestFriendsDataAccess implements LoadFriendsDataAccessInterface {
    @Override
    public List<User> findFriends(UUID id) {
      requestedUserId = id;
      if (databaseFails) {
        throw new IllegalStateException("Unable to load friends.");
      }
      return storedFriends;
    }
  }
}
