package superbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import entities.users.FriendshipStatus;
import org.junit.jupiter.api.Test;

/** Tests translation between Supabase and domain friendship statuses. */
class SupabaseFriendshipStatusMapperTest {
    /** Verifies that a pending database status maps to a sent request. */
    @Test
    void mapsPendingToSentRequest() {
        assertEquals(
                FriendshipStatus.SENT_REQUEST,
                SupabaseFriendshipStatusMapper.toDomainStatus("PENDING"));
    }

    /** Verifies that an added database status maps to an added friendship. */
    @Test
    void mapsAddedStatus() {
        assertEquals(
                FriendshipStatus.ADDED,
                SupabaseFriendshipStatusMapper.toDomainStatus("ADDED"));
    }

    /** Verifies that an unsupported database status is rejected. */
    @Test
    void rejectsUnsupportedDatabaseStatus() {
        assertThrows(
                IllegalArgumentException.class,
                () -> SupabaseFriendshipStatusMapper.toDomainStatus("SENT_REQUEST"));
    }

    /** Verifies that a null database status is rejected with the same error type. */
    @Test
    void rejectsNullDatabaseStatus() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> SupabaseFriendshipStatusMapper.toDomainStatus(null));

        assertEquals(
                "Unsupported friendship status from database: null",
                exception.getMessage());
    }
}
