package app_business_rules.refresh;

import static org.junit.jupiter.api.Assertions.assertEquals;

import entities.users.CurrencyType;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Tests the preferred currency in refreshed user snapshots. */
class RefreshCurrencyCoverageTest {

  @Test
  void preservesSelectedCurrency() {
    UUID userId = UUID.randomUUID();

    RefreshOutputData.UserSnapshot snapshot =
        new RefreshOutputData.UserSnapshot(
            userId, "alice", "Alice", "Smith", CurrencyType.CAD);

    RefreshOutputData output = new RefreshOutputData(List.of(snapshot));

    assertEquals(userId, output.getUsers().get(0).getUserId());
    assertEquals(CurrencyType.CAD, output.getUsers().get(0).getCurrencyType());
  }

  @Test
  void defaultsToUsdForLegacyConstructor() {
    RefreshOutputData.UserSnapshot snapshot =
        new RefreshOutputData.UserSnapshot(
            UUID.randomUUID(), "alice", "Alice", "Smith");

    assertEquals(CurrencyType.USD, snapshot.getCurrencyType());
  }
}
