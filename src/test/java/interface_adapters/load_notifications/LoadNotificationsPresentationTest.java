package interface_adapters.load_notifications;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app_business_rules.load_notifications.LoadNotificationsInteractor;
import app_business_rules.load_notifications.LoadNotificationsOutputData;
import entities.notifications.NotifNewExpenseAdded;
import entities.notifications.NotifNewFriendRequest;
import entities.notifications.Notification;
import entities.notifications.NotificationType;
import interface_adapters.session.InMemorySessionState;
import java.beans.PropertyChangeListener;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** Tests notification presentation and controller integration. */
class LoadNotificationsPresentationTest {

    private static final UUID RECEIVER = UUID.randomUUID();
    private static final UUID SENDER = UUID.randomUUID();
    private static final Instant CREATED_AT =
            Instant.parse("2026-11-30T12:00:00Z");

    @Test
    void controllerDelegatesToInputBoundary() {
        AtomicInteger calls = new AtomicInteger();

        new LoadNotificationsController(
                calls::incrementAndGet).execute();

        assertEquals(1, calls.get());
    }

    @Test
    void controllerRejectsNullBoundary() {
        assertThrows(NullPointerException.class,
                () -> new LoadNotificationsController(null));
    }

    @Test
    void presenterMapsEntityToPresentationItem() {
        LoadNotificationsViewModel model =
                new LoadNotificationsViewModel();

        Notification entity = friendRequest();

        new LoadNotificationsPresenter(model)
                .prepareSuccessView(new LoadNotificationsOutputData(
                        RECEIVER, List.of(entity)));

        assertTrue(model.isSuccessful());
        assertEquals(RECEIVER, model.getReceiverId());
        assertNull(model.getErrorMessage());
        assertEquals(1, model.getNotifications().size());

        NotificationItem item = model.getNotifications().get(0);

        assertEquals(entity.getId(), item.id());
        assertEquals(SENDER, item.senderId());
        assertEquals(NotificationType.NEW_FRIEND_REQUEST, item.type());
        assertEquals("alice sent you a friend request.", item.message());
        assertEquals(CREATED_AT, item.createdAt());
    }

    @Test
    void presenterPreservesOrderAndExpenseMessage() {
        LoadNotificationsViewModel model =
                new LoadNotificationsViewModel();

        Notification friend = friendRequest();
        Notification expense = new NotifNewExpenseAdded(
                UUID.randomUUID(),
                SENDER,
                RECEIVER,
                false,
                CREATED_AT,
                "alice",
                UUID.randomUUID(),
                "Dinner",
                24.50);

        new LoadNotificationsPresenter(model)
                .prepareSuccessView(new LoadNotificationsOutputData(
                        RECEIVER, List.of(friend, expense)));

        assertEquals(2, model.getNotifications().size());
        assertEquals(friend.getId(),
                model.getNotifications().get(0).id());
        assertEquals(expense.getId(),
                model.getNotifications().get(1).id());
        assertEquals(expense.getMessage(),
                model.getNotifications().get(1).message());
    }

    @Test
    void emptyInboxIsPresentedSuccessfully() {
        LoadNotificationsViewModel model =
                new LoadNotificationsViewModel();

        new LoadNotificationsPresenter(model)
                .prepareSuccessView(new LoadNotificationsOutputData(
                        RECEIVER, List.of()));

        assertTrue(model.isSuccessful());
        assertTrue(model.getNotifications().isEmpty());
        assertEquals(RECEIVER, model.getReceiverId());
        assertNull(model.getErrorMessage());
    }

    @Test
    void failureRemovesPreviousNotificationData() {
        LoadNotificationsViewModel model = populatedModel();

        new LoadNotificationsPresenter(model)
                .prepareFailView("Failed to load notifications.");

        assertFalse(model.isSuccessful());
        assertNull(model.getReceiverId());
        assertTrue(model.getNotifications().isEmpty());
        assertEquals("Failed to load notifications.",
                model.getErrorMessage());
    }

    @Test
    void successClearsPreviousError() {
        LoadNotificationsViewModel model =
                new LoadNotificationsViewModel();

        model.setError("Previous failure.");

        new LoadNotificationsPresenter(model)
                .prepareSuccessView(new LoadNotificationsOutputData(
                        RECEIVER, List.of(friendRequest())));

        assertTrue(model.isSuccessful());
        assertNull(model.getErrorMessage());
        assertEquals(RECEIVER, model.getReceiverId());
        assertEquals(1, model.getNotifications().size());
    }

    @Test
    void clearRemovesAllPreviousState() {
        LoadNotificationsViewModel model = populatedModel();

        model.clear();

        assertFalse(model.isSuccessful());
        assertNull(model.getReceiverId());
        assertNull(model.getErrorMessage());
        assertTrue(model.getNotifications().isEmpty());

        model.setError("Old error.");
        model.clear();

        assertNull(model.getErrorMessage());
    }

    @Test
    void presentationListIsDefensivelyCopied() {
        LoadNotificationsViewModel model = populatedModel();

        List<NotificationItem> items =
                new ArrayList<>(model.getNotifications());

        model.setSuccess(RECEIVER, items);
        items.clear();

        assertEquals(1, model.getNotifications().size());
        assertThrows(UnsupportedOperationException.class,
                () -> model.getNotifications().clear());
    }

    @Test
    void stateChangesNotifyListeners() {
        LoadNotificationsViewModel model =
                new LoadNotificationsViewModel();

        AtomicInteger events = new AtomicInteger();

        PropertyChangeListener listener = event -> {
            assertEquals(LoadNotificationsViewModel.STATE,
                    event.getPropertyName());
            assertSame(model, event.getNewValue());
            events.incrementAndGet();
        };

        model.addPropertyChangeListener(listener);

        model.setSuccess(RECEIVER, List.of());
        model.setError("Failed.");
        model.clear();

        assertEquals(3, events.get());

        model.removePropertyChangeListener(listener);
        model.clear();

        assertEquals(3, events.get());
    }

    @Test
    void controllerInteractorPresenterPipelineWorks() {
        InMemorySessionState session =
                new InMemorySessionState();

        session.setCurrentUserId(RECEIVER);

        LoadNotificationsViewModel model =
                new LoadNotificationsViewModel();

        LoadNotificationsController controller =
                new LoadNotificationsController(
                        new LoadNotificationsInteractor(
                                id -> {
                                    assertEquals(RECEIVER, id);
                                    return List.of(friendRequest());
                                },
                                new LoadNotificationsPresenter(model),
                                session));

        controller.execute();

        assertTrue(model.isSuccessful());
        assertEquals(RECEIVER, model.getReceiverId());
        assertEquals(1, model.getNotifications().size());

        session.clear();
        controller.execute();

        assertFalse(model.isSuccessful());
        assertTrue(model.getNotifications().isEmpty());
        assertNull(model.getReceiverId());
        assertEquals(
                "You must be logged in to view notifications.",
                model.getErrorMessage());
    }

    @Test
    void presenterRejectsNullViewModel() {
        assertThrows(NullPointerException.class,
                () -> new LoadNotificationsPresenter(null));
    }

    @Test
    void invalidSuccessInputDoesNotCorruptExistingState() {
        LoadNotificationsViewModel model = populatedModel();

        assertThrows(NullPointerException.class,
                () -> model.setSuccess(null, List.of()));

        assertThrows(NullPointerException.class,
                () -> model.setSuccess(RECEIVER, null));

        assertTrue(model.isSuccessful());
        assertEquals(RECEIVER, model.getReceiverId());
        assertEquals(1, model.getNotifications().size());
    }

    private static Notification friendRequest() {
        return new NotifNewFriendRequest(
                UUID.randomUUID(),
                SENDER,
                RECEIVER,
                false,
                CREATED_AT,
                "alice");
    }

    private static LoadNotificationsViewModel populatedModel() {
        LoadNotificationsViewModel model =
                new LoadNotificationsViewModel();

        new LoadNotificationsPresenter(model)
                .prepareSuccessView(new LoadNotificationsOutputData(
                        RECEIVER, List.of(friendRequest())));

        return model;
    }
}
