package superbase;

import entities.users.FriendshipStatus;

/** Maps friendship status values stored by Supabase to domain statuses. */
final class SupabaseFriendshipStatusMapper {
    private SupabaseFriendshipStatusMapper() {
    }

    /**
     * Converts a database friendship status to its domain status.
     *
     * @param databaseStatus the status stored by Supabase
     * @return the corresponding domain status
     * @throws IllegalArgumentException if the database status is unsupported or null
     */
    static FriendshipStatus toDomainStatus(String databaseStatus) {
        if (databaseStatus == null) {
            throw new IllegalArgumentException(
                    "Unsupported friendship status from database: null");
        }
        return switch (databaseStatus) {
            case "PENDING" -> FriendshipStatus.SENT_REQUEST;
            case "ADDED" -> FriendshipStatus.ADDED;
            default -> throw new IllegalArgumentException(
                    "Unsupported friendship status from database: " + databaseStatus);
        };
    }
}
