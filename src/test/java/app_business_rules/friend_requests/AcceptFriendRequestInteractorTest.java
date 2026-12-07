package app_business_rules.friend_requests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Tests the accept-friend-request interactor. */
class AcceptFriendRequestInteractorTest {

  @Test
  void executeUpdatesFriendshipAndPresentsSuccess() {
    InMemoryDataAccess dataAccess = new InMemoryDataAccess();
    RecordingPresenter presenter = new RecordingPresenter();
    UUID notificationId = UUID.randomUUID();
    UUID requesterId = UUID.randomUUID();
    UUID receiverId = UUID.randomUUID();
    UUID friendshipId = UUID.randomUUID();
    dataAccess.result = friendshipId;

    new AcceptFriendRequestInteractor(dataAccess, presenter)
        .execute(
            new AcceptFriendRequestInputData(notificationId, requesterId, receiverId));

    assertEquals(notificationId, dataAccess.notificationId);
    assertEquals(requesterId, dataAccess.requesterId);
    assertEquals(receiverId, dataAccess.receiverId);
    assertEquals(friendshipId, presenter.output.friendshipId());
    assertEquals("ADDED", presenter.output.status());
    assertNull(presenter.failureMessage);
  }

  @Test
  void executeRejectsMissingNotificationId() {
    assertInvalidInput(
        new AcceptFriendRequestInputData(null, UUID.randomUUID(), UUID.randomUUID()));
  }

  @Test
  void executeRejectsMissingRequesterId() {
    assertInvalidInput(
        new AcceptFriendRequestInputData(UUID.randomUUID(), null, UUID.randomUUID()));
  }

  @Test
  void executeRejectsMissingReceiverId() {
    assertInvalidInput(
        new AcceptFriendRequestInputData(UUID.randomUUID(), UUID.randomUUID(), null));
  }

  private void assertInvalidInput(AcceptFriendRequestInputData input) {
    InMemoryDataAccess dataAccess = new InMemoryDataAccess();
    RecordingPresenter presenter = new RecordingPresenter();

    new AcceptFriendRequestInteractor(dataAccess, presenter).execute(input);

    assertNull(dataAccess.notificationId);
    assertNull(presenter.output);
    assertEquals(
        "Notification id and both user ids are required.", presenter.failureMessage);
  }

  @Test
  void executeRejectsSelfRequest() {
    InMemoryDataAccess dataAccess = new InMemoryDataAccess();
    RecordingPresenter presenter = new RecordingPresenter();
    UUID userId = UUID.randomUUID();

    new AcceptFriendRequestInteractor(dataAccess, presenter)
        .execute(new AcceptFriendRequestInputData(UUID.randomUUID(), userId, userId));

    assertNull(dataAccess.notificationId);
    assertNull(presenter.output);
    assertEquals("Cannot accept a friend request from yourself.", presenter.failureMessage);
  }

  @Test
  void executeRejectsAlreadyHandledRequest() {
    InMemoryDataAccess dataAccess = new InMemoryDataAccess();
    RecordingPresenter presenter = new RecordingPresenter();
    UUID notificationId = UUID.randomUUID();

    new AcceptFriendRequestInteractor(dataAccess, presenter)
        .execute(
            new AcceptFriendRequestInputData(
                notificationId, UUID.randomUUID(), UUID.randomUUID()));

    assertEquals(notificationId, dataAccess.notificationId);
    assertNull(presenter.output);
    assertEquals("Friend request was already handled.", presenter.failureMessage);
  }

  @Test
  void executePresentsDataAccessFailure() {
    RecordingPresenter presenter = new RecordingPresenter();

    new AcceptFriendRequestInteractor(
            (notificationId, requesterId, receiverId) -> {
              throw new IllegalStateException("Database unavailable.");
            },
            presenter)
        .execute(
            new AcceptFriendRequestInputData(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()));

    assertNull(presenter.output);
    assertEquals("Database unavailable.", presenter.failureMessage);
  }

  @Test
  void executePresentsDefaultDataAccessFailure() {
    RecordingPresenter presenter = new RecordingPresenter();

    new AcceptFriendRequestInteractor(
            (notificationId, requesterId, receiverId) -> {
              throw new IllegalStateException();
            },
            presenter)
        .execute(
            new AcceptFriendRequestInputData(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()));

    assertNull(presenter.output);
    assertEquals("Unable to accept friend request.", presenter.failureMessage);
  }

  private static class InMemoryDataAccess
      implements AcceptFriendRequestDataAccessInterface {
    private UUID notificationId;
    private UUID requesterId;
    private UUID receiverId;
    private UUID result;

    @Override
    public UUID acceptRequest(UUID notificationId, UUID requesterId, UUID receiverId) {
      this.notificationId = notificationId;
      this.requesterId = requesterId;
      this.receiverId = receiverId;
      return result;
    }
  }

  private static class RecordingPresenter
      implements AcceptFriendRequestOutputBoundary {
    private AcceptFriendRequestOutputData output;
    private String failureMessage;

    @Override
    public void prepareSuccessView(AcceptFriendRequestOutputData data) {
      output = data;
    }

    @Override
    public void prepareFailView(String message) {
      failureMessage = message;
    }
  }
}
