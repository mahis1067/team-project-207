package entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entities.expenses.ExchangeRatesProvider;
import entities.expenses.ExpenseFactory;
import entities.notifications.NotifExpensePaid;
import entities.notifications.NotifNewExpenseAdded;
import entities.users.CurrencyType;
import entities.users.UserFactory;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Tests currency validation and notification conversion without network access. */
class EntityCurrencyCoverageTest {

  private static final ExchangeRatesProvider RATES =
      () -> Map.of(
          CurrencyType.USD, BigDecimal.ONE,
          CurrencyType.CAD, new BigDecimal("1.25"),
          CurrencyType.MXN, new BigDecimal("20"));

  private static final Instant CREATED_AT =
      Instant.parse("2026-11-30T12:00:00Z");

  /** Invalid monetary amounts must be rejected before retrieving rates. */
  @Test
  void rejectsInvalidConversionAmounts() {
    for (double amount : new double[] {
        -1, Double.NaN, Double.POSITIVE_INFINITY
    }) {
      IllegalArgumentException error = assertThrows(
          IllegalArgumentException.class,
          () -> ExpenseFactory.convertAmount(
              amount, CurrencyType.USD, CurrencyType.CAD,
              () -> {
                throw new AssertionError("Unexpected rate lookup.");
              }));

      assertEquals(
          "Amount must be finite and non-negative.", error.getMessage());
    }
  }

  /** A missing or invalid source rate must prevent conversion. */
  @Test
  void rejectsInvalidSourceRates() {
    for (Map<CurrencyType, BigDecimal> rates : List.of(
        Map.of(CurrencyType.USD, BigDecimal.ONE),
        Map.of(CurrencyType.USD, BigDecimal.ONE,
            CurrencyType.CAD, BigDecimal.ZERO),
        Map.of(CurrencyType.USD, BigDecimal.ONE,
            CurrencyType.CAD, new BigDecimal("-1")))) {

      IllegalStateException error = assertThrows(
          IllegalStateException.class,
          () -> ExpenseFactory.convertAmount(
              100, CurrencyType.CAD, CurrencyType.USD, () -> rates));

      assertEquals(
          "No valid exchange rate is available for "
              + CurrencyType.CAD + ".", error.getMessage());
    }
  }

  /** A missing or invalid destination rate must prevent conversion. */
  @Test
  void rejectsInvalidDestinationRates() {
    for (Map<CurrencyType, BigDecimal> rates : List.of(
        Map.of(CurrencyType.USD, BigDecimal.ONE),
        Map.of(CurrencyType.USD, BigDecimal.ONE,
            CurrencyType.CAD, BigDecimal.ZERO),
        Map.of(CurrencyType.USD, BigDecimal.ONE,
            CurrencyType.CAD, new BigDecimal("-1")))) {

      IllegalStateException error = assertThrows(
          IllegalStateException.class,
          () -> ExpenseFactory.convertAmount(
              100, CurrencyType.USD, CurrencyType.CAD, () -> rates));

      assertEquals(
          "No valid exchange rate is available for "
              + CurrencyType.CAD + ".", error.getMessage());
    }
  }

  /** Stored currency codes are normalized before parsing. */
  @Test
  void parsesNormalizedCurrencyCode() {
    assertEquals(CurrencyType.CAD, CurrencyType.fromCode(" cad "));
  }

  /** A null currency code is invalid. */
  @Test
  void rejectsNullCurrencyCode() {
    assertEquals(
        "Currency code cannot be null.",
        assertThrows(
            IllegalArgumentException.class,
            () -> CurrencyType.fromCode(null)).getMessage());
  }

  /** An unsupported currency code is invalid. */
  @Test
  void rejectsUnsupportedCurrencyCode() {
    assertEquals(
        "Unsupported currency code: INVALID",
        assertThrows(
            IllegalArgumentException.class,
            () -> CurrencyType.fromCode("INVALID")).getMessage());
  }

  /** Currency codes unsupported by Java still have a readable format. */
  @Test
  void formatsCurrencyWithoutJavaSymbol() {
    assertEquals("12.50 CNH", CurrencyType.CNH.formatAmount(12.50));
  }

  /** User creation requires a preferred currency. */
  @Test
  void rejectsNullUserCurrency() {
    assertEquals(
        "Currency type cannot be null.",
        assertThrows(
            IllegalArgumentException.class,
            () -> UserFactory.create(
                UUID.randomUUID(), "alice", "hash",
                "Alice", "Smith", List.of(), null)).getMessage());
  }

  /** A new expense displays both currencies when they differ. */
  @Test
  void addedNotificationDisplaysBothCurrencies() {
    NotifNewExpenseAdded notification = new NotifNewExpenseAdded(
        UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
        false, CREATED_AT, "alice", UUID.randomUUID(),
        "Dinner", 80, CurrencyType.CAD, "pending");

    assertEquals(
        "alice added an expense: Dinner ("
            + CurrencyType.CAD.formatAmount(100)
            + " / " + CurrencyType.MXN.formatAmount(1600) + ").",
        notification.getDualCurrencyMessage(CurrencyType.MXN, RATES));
  }

  /** Matching currencies are displayed only once. */
  @Test
  void addedNotificationAvoidsDuplicateCurrency() {
    NotifNewExpenseAdded notification = new NotifNewExpenseAdded(
        UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
        false, CREATED_AT, "alice", UUID.randomUUID(),
        "Dinner", 80, CurrencyType.CAD, "pending");

    assertEquals(
        "alice added an expense: Dinner ("
            + CurrencyType.CAD.formatAmount(100) + ").",
        notification.getDualCurrencyMessage(CurrencyType.CAD, RATES));
  }

  /** A paid expense displays both currencies when they differ. */
  @Test
  void paidNotificationDisplaysBothCurrencies() {
    NotifExpensePaid notification = paidNotification(CurrencyType.CAD);

    assertEquals(
        "alice paid the expense: Dinner ("
            + CurrencyType.CAD.formatAmount(100)
            + " / " + CurrencyType.MXN.formatAmount(1600) + ").",
        notification.getDualCurrencyMessage(CurrencyType.MXN, RATES));
  }

  /** Matching currencies are displayed only once for a paid expense. */
  @Test
  void paidNotificationAvoidsDuplicateCurrency() {
    assertEquals(
        "alice paid the expense: Dinner ("
            + CurrencyType.CAD.formatAmount(100) + ").",
        paidNotification(CurrencyType.CAD)
            .getDualCurrencyMessage(CurrencyType.CAD, RATES));
  }

  /** The existing recipient-currency overload uses injected rates. */
  @Test
  void paidNotificationUsesInjectedRates() {
    assertEquals(
        "alice paid the expense: Dinner ("
            + CurrencyType.MXN.formatAmount(1600) + ").",
        paidNotification(CurrencyType.CAD)
            .getMessage(CurrencyType.MXN, RATES));
  }

  /** The default overload remains usable for USD without an API call. */
  @Test
  void paidNotificationDefaultOverloadSupportsUsd() {
    assertEquals(
        "alice paid the expense: Dinner ($80.00 USD).",
        paidNotification(CurrencyType.USD)
            .getDualCurrencyMessage(CurrencyType.USD));
  }

  private static NotifExpensePaid paidNotification(CurrencyType currency) {
    return new NotifExpensePaid(
        UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
        false, CREATED_AT, "alice", UUID.randomUUID(),
        "Dinner", 80, currency);
  }
}
