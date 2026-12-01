package frameworks_and_drivers.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app_business_rules.load_notifications.LoadNotificationsDataAccessInterface;
import entities.notifications.NotifNewFriendRequest;
import entities.notifications.Notification;
import interface_adapters.session.InMemorySessionState;
import interface_adapters.view_manager.ViewManagerModel;
import interface_adapters.view_manager.ViewNames;
import java.awt.Component;
import java.awt.Container;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/** Tests asynchronous notification loading and session isolation. */
class NotificationLoadingCoordinatorTest {

    private static final UUID USER = UUID.randomUUID();
    private static final UUID OTHER = UUID.randomUUID();
    private static final String MESSAGE =
            "alice sent you a friend request.";

    @Test
    void loadsInBackgroundAndRendersOnEventThread()
            throws Exception {
        AtomicBoolean backgroundThread = new AtomicBoolean();
        AtomicReference<UUID> requestedUser = new AtomicReference<>();

        Fixture fixture = create(id -> {
            backgroundThread.set(
                    !SwingUtilities.isEventDispatchThread());
            requestedUser.set(id);
            return List.of(notification(id, "alice"));
        });

        activate(fixture);

        awaitLabel(fixture, MESSAGE);

        assertTrue(backgroundThread.get());
        assertEquals(USER, requestedUser.get());

        SwingUtilities.invokeAndWait(() ->
                assertEquals(1, fixture.view.getPendingCount()));
    }

    @Test
    void unauthenticatedUserDoesNotQueryDatabase()
            throws Exception {
        AtomicInteger calls = new AtomicInteger();

        Fixture fixture = create(id -> {
            calls.incrementAndGet();
            return List.of();
        });

        SwingUtilities.invokeAndWait(() -> {
            fixture.session.clear();
            fixture.navigation.setActiveView(
                    ViewNames.NOTIFICATIONS);

            assertTrue(hasLabel(fixture.view,
                    "You must be logged in to view notifications."));
        });

        assertEquals(0, calls.get());
    }

    @Test
    void persistenceFailureDisplaysError()
            throws Exception {
        Fixture fixture = create(id -> {
            throw new IllegalStateException("Database unavailable.");
        });

        activate(fixture);

        awaitLabel(fixture, "Failed to load notifications.");
    }

    @Test
    void emptyInboxDisplaysCaughtUpMessage()
            throws Exception {
        Fixture fixture = create(id -> List.of());

        activate(fixture);

        awaitLabel(fixture, "You're all caught up.");
    }

    @Test
    void leavingPageClearsLoadedNotifications()
            throws Exception {
        Fixture fixture = create(
                id -> List.of(notification(id, "alice")));

        activate(fixture);
        awaitLabel(fixture, MESSAGE);

        SwingUtilities.invokeAndWait(() -> {
            fixture.navigation.setActiveView(ViewNames.DASHBOARD);

            assertFalse(hasLabel(fixture.view, MESSAGE));
            assertEquals(0, fixture.view.getPendingCount());
        });
    }

    @Test
    void cancelledRequestCannotOverwriteNewUsersInbox()
            throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch oldFinished = new CountDownLatch(1);

        Fixture fixture = create(id -> {
            if (USER.equals(id)) {
                started.countDown();

                try {
                    awaitUninterruptibly(release);
                    return List.of(notification(id, "alice"));
                } finally {
                    oldFinished.countDown();
                }
            }

            return List.of(notification(id, "bob"));
        });

        try {
            activate(fixture);
            assertTrue(started.await(5, TimeUnit.SECONDS));

            SwingUtilities.invokeAndWait(() -> {
                fixture.navigation.setActiveView(ViewNames.LOGIN);
                fixture.session.clear();
                fixture.session.setCurrentUserId(OTHER);
                fixture.navigation.setActiveView(
                        ViewNames.NOTIFICATIONS);
            });

            awaitLabel(fixture,
                    "bob sent you a friend request.");

            release.countDown();
            assertTrue(oldFinished.await(5, TimeUnit.SECONDS));

            SwingUtilities.invokeAndWait(() -> {
                assertFalse(hasLabel(fixture.view, MESSAGE));
                assertTrue(hasLabel(fixture.view,
                        "bob sent you a friend request."));
                assertEquals(1, fixture.view.getPendingCount());
            });
        } finally {
            release.countDown();
        }
    }

    @Test
    void reopeningPageReloadsWithoutDuplicatingCards()
            throws Exception {
        AtomicInteger calls = new AtomicInteger();

        Fixture fixture = create(id -> {
            int number = calls.incrementAndGet();
            return List.of(notification(id, "user" + number));
        });

        activate(fixture);
        awaitLabel(fixture,
                "user1 sent you a friend request.");

        SwingUtilities.invokeAndWait(() -> {
            fixture.navigation.setActiveView(ViewNames.DASHBOARD);
            fixture.navigation.setActiveView(ViewNames.NOTIFICATIONS);
        });

        awaitLabel(fixture,
                "user2 sent you a friend request.");

        SwingUtilities.invokeAndWait(() -> {
            assertFalse(hasLabel(fixture.view,
                    "user1 sent you a friend request."));
            assertEquals(1, fixture.view.getPendingCount());
        });

        assertEquals(2, calls.get());
    }

    private static Fixture create(
            LoadNotificationsDataAccessInterface dataAccess)
            throws Exception {
        AtomicReference<Fixture> result = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            Fixture fixture = new Fixture(dataAccess);
            result.set(fixture);
        });

        return result.get();
    }

    private static void activate(Fixture fixture)
            throws Exception {
        SwingUtilities.invokeAndWait(() ->
                fixture.navigation.setActiveView(
                        ViewNames.NOTIFICATIONS));
    }

    private static void awaitLabel(
            Fixture fixture, String text) throws Exception {
        long deadline = System.nanoTime()
                + TimeUnit.SECONDS.toNanos(5);

        while (System.nanoTime() < deadline) {
            AtomicBoolean found = new AtomicBoolean();

            SwingUtilities.invokeAndWait(() ->
                    found.set(hasLabel(fixture.view, text)));

            if (found.get()) {
                return;
            }

            Thread.sleep(10);
        }

        throw new AssertionError(
                "Timed out waiting for visible label: " + text);
    }

    private static boolean hasLabel(
            Component component, String text) {
        if (component instanceof JLabel label
                && label.isVisible()
                && text.equals(label.getText())) {
            return true;
        }

        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                if (hasLabel(child, text)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static void awaitUninterruptibly(
            CountDownLatch latch) {
        boolean interrupted = false;

        try {
            while (true) {
                try {
                    if (!latch.await(5, TimeUnit.SECONDS)) {
                        throw new AssertionError(
                                "Timed out waiting to release request.");
                    }
                    return;
                } catch (InterruptedException exception) {
                    interrupted = true;
                }
            }
        } finally {
            if (interrupted) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private static Notification notification(
            UUID receiverId, String senderName) {
        return new NotifNewFriendRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                receiverId,
                false,
                Instant.now(),
                senderName);
    }

    private static final class Fixture {
        private final InMemorySessionState session =
                new InMemorySessionState();

        private final ViewManagerModel navigation =
                new ViewManagerModel();

        private final NotificationsView view =
                new NotificationsView(navigation);

        Fixture(LoadNotificationsDataAccessInterface dataAccess) {
            session.setCurrentUserId(USER);

            new NotificationLoadingCoordinator(
                    view, navigation, session, dataAccess);
        }
    }
}
