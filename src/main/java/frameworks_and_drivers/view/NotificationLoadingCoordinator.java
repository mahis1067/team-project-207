package frameworks_and_drivers.view;

import app_business_rules.load_notifications.LoadNotificationsDataAccessInterface;
import app_business_rules.load_notifications.LoadNotificationsInteractor;
import app_business_rules.logout.SessionState;
import interface_adapters.load_notifications.LoadNotificationsController;
import interface_adapters.load_notifications.LoadNotificationsPresenter;
import interface_adapters.load_notifications.LoadNotificationsViewModel;
import interface_adapters.view_manager.ViewManagerModel;
import interface_adapters.view_manager.ViewNames;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/** Coordinates asynchronous loading of the notification inbox. */
public final class NotificationLoadingCoordinator {

    private final NotificationsView view;
    private final ViewManagerModel navigation;
    private final SessionState session;
    private final LoadNotificationsDataAccessInterface dataAccess;

    private SwingWorker<LoadNotificationsViewModel, Void> worker;
    private long generation;

    /**
     * Creates the coordinator and registers its navigation listener.
     *
     * @param view the notifications screen
     * @param navigation the application navigation model
     * @param session the authenticated session
     * @param dataAccess the notification persistence boundary
     */
    public NotificationLoadingCoordinator(
            NotificationsView view,
            ViewManagerModel navigation,
            SessionState session,
            LoadNotificationsDataAccessInterface dataAccess) {
        this.view = Objects.requireNonNull(view);
        this.navigation = Objects.requireNonNull(navigation);
        this.session = Objects.requireNonNull(session);
        this.dataAccess = Objects.requireNonNull(dataAccess);

        navigation.addPropertyChangeListener(event -> {
            if (ViewManagerModel.ACTIVE_VIEW.equals(
                    event.getPropertyName())) {
                onNavigationChanged();
            }
        });
    }

    /** Reloads the current inbox when the page is active. */
    public void reload() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::reload);
            return;
        }

        invalidateRequest();

        if (!ViewNames.NOTIFICATIONS.equals(
                navigation.getActiveView())) {
            view.clearNotifications();
            return;
        }

        UUID receiverId = session.getCurrentUserId();

        if (receiverId == null) {
            view.showLoadingError(
                    "You must be logged in to view notifications.");
            return;
        }

        long requestGeneration = generation;

        view.showLoading();

        worker = new SwingWorker<>() {
            @Override
            protected LoadNotificationsViewModel doInBackground() {
                LoadNotificationsViewModel model =
                        new LoadNotificationsViewModel();

                // Each worker owns its private presentation state.
                SessionState requestSession =
                        new FixedRequestSession(receiverId);

                LoadNotificationsController controller =
                        new LoadNotificationsController(
                                new LoadNotificationsInteractor(
                                        dataAccess,
                                        new LoadNotificationsPresenter(model),
                                        requestSession));

                controller.execute();
                return model;
            }

            @Override
            protected void done() {
                if (requestGeneration != generation
                        || isCancelled()) {
                    return;
                }

                if (!ViewNames.NOTIFICATIONS.equals(
                        navigation.getActiveView())
                        || !receiverId.equals(
                                session.getCurrentUserId())) {
                    view.clearNotifications();
                    return;
                }

                try {
                    LoadNotificationsViewModel model = get();

                    if (model.isSuccessful()
                            && receiverId.equals(model.getReceiverId())) {
                        view.showNotifications(model.getNotifications());
                    } else {
                        String error = model.getErrorMessage();
                        view.showLoadingError(error == null
                                ? "Failed to load notifications."
                                : error);
                    }
                } catch (CancellationException exception) {
                    view.clearNotifications();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    view.showLoadingError(
                            "Notification loading was interrupted.");
                } catch (ExecutionException exception) {
                    view.showLoadingError(
                            "Failed to load notifications.");
                }
            }
        };

        worker.execute();
    }

    private void onNavigationChanged() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::onNavigationChanged);
            return;
        }

        if (ViewNames.NOTIFICATIONS.equals(
                navigation.getActiveView())) {
            reload();
        } else {
            invalidateRequest();
            view.clearNotifications();
        }
    }

    private void invalidateRequest() {
        generation++;

        if (worker != null) {
            worker.cancel(true);
            worker = null;
        }
    }

    private static final class FixedRequestSession
            implements SessionState {

        private final UUID receiverId;

        FixedRequestSession(UUID receiverId) {
            this.receiverId = receiverId;
        }

        @Override
        public UUID getCurrentUserId() {
            return receiverId;
        }

        @Override
        public void setCurrentUserId(UUID userId) {
            throw new UnsupportedOperationException(
                    "Request session is read-only.");
        }

        @Override
        public void clear() {
            throw new UnsupportedOperationException(
                    "Request session is read-only.");
        }
    }
}
