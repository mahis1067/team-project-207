package app_business_rules.load_notifications;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import app_business_rules.logout.SessionState;
import entities.notifications.NotifNewFriendRequest;
import entities.notifications.Notification;
import interface_adapters.session.InMemorySessionState;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Tests notification loading and authenticated receiver validation. */
class LoadNotificationsInteractorTest {

    private static final UUID RECEIVER = UUID.randomUUID();
    private static final UUID OTHER = UUID.randomUUID();

    @Test
    void loadsNotificationsForAuthenticatedUser() {
        Fixture fixture = new Fixture();
        Notification notification = notification(RECEIVER, false);

        fixture.interactor(id -> {
            assertEquals(RECEIVER, id);
            return List.of(notification);
        }).execute();

        assertNull(fixture.presenter.error);
        assertEquals(RECEIVER,
                fixture.presenter.output.getReceiverId());
        assertEquals(1,
                fixture.presenter.output.getNotifications().size());
        assertSame(notification,
                fixture.presenter.output.getNotifications().get(0));
        assertEquals(1, fixture.presenter.successCalls);
        assertEquals(0, fixture.presenter.failureCalls);
    }

    @Test
    void emptyInboxIsSuccessful() {
        Fixture fixture = new Fixture();

        fixture.interactor(id -> List.of()).execute();

        assertEquals(List.of(),
                fixture.presenter.output.getNotifications());
        assertEquals(1, fixture.presenter.successCalls);
        assertEquals(0, fixture.presenter.failureCalls);
    }

    @Test
    void unauthenticatedUserDoesNotAccessPersistence() {
        Fixture fixture = new Fixture();
        fixture.session.clear();

        fixture.interactor(id -> {
            throw new AssertionError("Unexpected database access.");
        }).execute();

        fixture.assertFailure(
                "You must be logged in to view notifications.");
    }

    @Test
    void persistenceFailureIsPresented() {
        Fixture fixture = new Fixture();

        fixture.interactor(id -> {
            throw new IllegalStateException("Database unavailable.");
        }).execute();

        fixture.assertFailure("Failed to load notifications.");
    }

    @Test
    void nullResultIsRejected() {
        Fixture fixture = new Fixture();

        fixture.interactor(id -> null).execute();

        fixture.assertFailure("Failed to load notifications.");
    }

    @Test
    void nullNotificationIsRejected() {
        Fixture fixture = new Fixture();

        fixture.interactor(id ->
                Arrays.asList((Notification) null)).execute();

        fixture.assertFailure("Invalid notification data received.");
    }

    @Test
    void anotherUsersNotificationIsRejected() {
        Fixture fixture = new Fixture();

        fixture.interactor(id ->
                List.of(notification(OTHER, false))).execute();

        fixture.assertFailure("Invalid notification data received.");
    }

    @Test
    void readNotificationIsRejected() {
        Fixture fixture = new Fixture();

        fixture.interactor(id ->
                List.of(notification(RECEIVER, true))).execute();

        fixture.assertFailure("Invalid notification data received.");
    }

    @Test
    void sessionChangeDuringLoadingIsRejected() {
        Fixture fixture = new Fixture();

        fixture.interactor(id -> {
            fixture.session.setCurrentUserId(OTHER);
            return List.of(notification(RECEIVER, false));
        }).execute();

        fixture.assertFailure("Your session has changed.");
    }

    @Test
    void logoutDuringLoadingIsRejected() {
        Fixture fixture = new Fixture();

        fixture.interactor(id -> {
            fixture.session.clear();
            return List.of(notification(RECEIVER, false));
        }).execute();

        fixture.assertFailure("Your session has changed.");
    }

    @Test
    void outputListIsDefensivelyCopied() {
        Notification notification = notification(RECEIVER, false);
        List<Notification> source = new ArrayList<>();
        source.add(notification);

        LoadNotificationsOutputData output =
                new LoadNotificationsOutputData(RECEIVER, source);

        source.clear();

        assertEquals(RECEIVER, output.getReceiverId());
        assertEquals(1, output.getNotifications().size());

        assertThrows(UnsupportedOperationException.class,
                () -> output.getNotifications().clear());
    }

    @Test
    void constructorRejectsMissingDependencies() {
        Fixture fixture = new Fixture();

        LoadNotificationsDataAccessInterface dataAccess =
                id -> List.of();

        assertThrows(NullPointerException.class,
                () -> new LoadNotificationsInteractor(
                        null, fixture.presenter, fixture.session));

        assertThrows(NullPointerException.class,
                () -> new LoadNotificationsInteractor(
                        dataAccess, null, fixture.session));

        assertThrows(NullPointerException.class,
                () -> new LoadNotificationsInteractor(
                        dataAccess, fixture.presenter, null));
    }

    private static Notification notification(
            UUID receiverId, boolean read) {
        return new NotifNewFriendRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                receiverId,
                read,
                Instant.parse("2026-11-30T12:00:00Z"),
                "alice");
    }

    private static final class Fixture {
        private final SessionState session =
                new InMemorySessionState();

        private final RecordingPresenter presenter =
                new RecordingPresenter();

        Fixture() {
            session.setCurrentUserId(RECEIVER);
        }

        LoadNotificationsInteractor interactor(
                LoadNotificationsDataAccessInterface dataAccess) {
            return new LoadNotificationsInteractor(
                    dataAccess, presenter, session);
        }

        void assertFailure(String message) {
            assertEquals(message, presenter.error);
            assertNull(presenter.output);
            assertEquals(0, presenter.successCalls);
            assertEquals(1, presenter.failureCalls);
        }
    }

    private static final class RecordingPresenter
            implements LoadNotificationsOutputBoundary {

        private LoadNotificationsOutputData output;
        private String error;
        private int successCalls;
        private int failureCalls;

        @Override
        public void prepareSuccessView(
                LoadNotificationsOutputData outputData) {
            output = outputData;
            successCalls++;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
            failureCalls++;
        }
    }
}
