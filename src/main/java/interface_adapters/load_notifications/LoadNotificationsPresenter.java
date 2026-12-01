package interface_adapters.load_notifications;

import app_business_rules.load_notifications.LoadNotificationsOutputBoundary;
import app_business_rules.load_notifications.LoadNotificationsOutputData;
import entities.notifications.Notification;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Converts notification entities into presentation data. */
public final class LoadNotificationsPresenter
        implements LoadNotificationsOutputBoundary {

    private final LoadNotificationsViewModel viewModel;

    /**
     * Creates the notification loading presenter.
     *
     * @param viewModel the notification presentation model
     */
    public LoadNotificationsPresenter(
            LoadNotificationsViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel);
    }

    @Override
    public void prepareSuccessView(
            LoadNotificationsOutputData outputData) {
        List<NotificationItem> items = new ArrayList<>();

        for (Notification notification : outputData.getNotifications()) {
            items.add(new NotificationItem(
                    notification.getId(),
                    notification.getSenderId(),
                    notification.getType(),
                    notification.getMessage(),
                    notification.getCreatedAt()));
        }

        viewModel.setSuccess(outputData.getReceiverId(), items);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.setError(errorMessage);
    }
}
