package superbase;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;
import com.google.gson.reflect.TypeToken;
import entities.notifications.Notification;
import entities.notifications.NotificationFactory;
import java.lang.reflect.Type;
import java.util.Map;

/** Converts persisted notification rows into domain entities. */
public final class NotificationRowMapper {

    private static final Gson GSON = new GsonBuilder()
            .setStrictness(Strictness.STRICT)
            .create();

    private static final Type PAYLOAD_TYPE =
            new TypeToken<Map<String, Object>>() { }.getType();

    private NotificationRowMapper() {
    }

    /**
     * Converts a database row into its corresponding notification entity.
     *
     * @param row the persisted notification row
     * @return the corresponding domain notification
     * @throws IllegalArgumentException if the row or payload is invalid
     */
    public static Notification toEntity(
            SupabaseNotificationDao.NotificationRow row) {
        if (row == null) {
            throw new IllegalArgumentException(
                    "Notification row cannot be null.");
        }

        if (row.payload() == null || row.payload().isBlank()) {
            throw new IllegalArgumentException(
                    "Notification payload cannot be empty.");
        }

        Map<String, Object> payload;

        try {
            JsonElement root = GSON.fromJson(
                    row.payload(), JsonElement.class);

            if (root == null || !root.isJsonObject()) {
                throw new IllegalArgumentException(
                        "Notification payload must be a JSON object.");
            }

            payload = GSON.fromJson(root, PAYLOAD_TYPE);
        } catch (JsonParseException exception) {
            throw new IllegalArgumentException(
                    "Invalid notification payload JSON.", exception);
        }

        return NotificationFactory.fromRecord(
                row.id(),
                row.senderId(),
                row.receiverId(),
                row.type(),
                payload,
                row.read(),
                row.createdAt());
    }
}
