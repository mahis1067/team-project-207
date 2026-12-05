package entities.expenses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import entities.users.User;
import entities.users.UserFactory;
import entities.users.CurrencyType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Tests expense creation and currency conversion. */
class ExpenseFactoryTest {

  /** Preserves all expense fields and participants supplied to the factory. */
  @Test
  void createBuildsExpense() {
    UUID expenseId = UUID.randomUUID();
    User creator = user("creator");
    User participant = user("participant");
    List<User> participants = List.of(creator, participant);
    LocalDateTime createdAt = LocalDateTime.of(2026, 11, 4, 12, 0);

    Expense expense = ExpenseFactory.create(new ExpenseDetails(
        expenseId, "Groceries", 12.50, creator, creator, participants, createdAt, "pending"));

    assertEquals(expenseId, expense.getExpenseId());
    assertEquals("Groceries", expense.getDescription());
    assertEquals(12.50, expense.getAmount());
    assertSame(creator, expense.getCreatedBy());
    assertSame(creator, expense.getPayer());
    assertEquals(participants, expense.getParticipants());
    assertEquals(createdAt, expense.getDateCreated());
    assertEquals("pending", expense.getStatusAll());
  }

  @Test
  void createConvertsPayerCurrencyToUsd() {
    User payer = UserFactory.create(
        UUID.randomUUID(), "payer", "hash", "First", "Last", List.of(), CurrencyType.CAD);
    Map<CurrencyType, BigDecimal> rates = new EnumMap<>(CurrencyType.class);
    rates.put(CurrencyType.USD, BigDecimal.ONE);
    rates.put(CurrencyType.CAD, new BigDecimal("1.25"));

    Expense expense =
        ExpenseFactory.create(
            new ExpenseDetails(
                UUID.randomUUID(),
                "Groceries",
                100,
                payer,
                payer,
                List.of(payer),
                LocalDateTime.now(),
                "pending"),
            () -> rates);

    assertEquals(80.00, expense.getAmount());
  }

  @Test
  void convertsBetweenCurrenciesUsingUsdBasedRates() {
    Map<CurrencyType, BigDecimal> rates = new EnumMap<>(CurrencyType.class);
    rates.put(CurrencyType.USD, BigDecimal.ONE);
    rates.put(CurrencyType.CAD, new BigDecimal("1.25"));
    rates.put(CurrencyType.INR, new BigDecimal("83"));

    assertEquals(
        80.00,
        ExpenseFactory.convertAmount(100, CurrencyType.CAD, CurrencyType.USD, () -> rates));
    assertEquals(
        6640.00,
        ExpenseFactory.convertAmount(80, CurrencyType.USD, CurrencyType.INR, () -> rates));

    Expense expense =
        ExpenseFactory.create(
            new ExpenseDetails(
                UUID.randomUUID(),
                "Groceries",
                80,
                user("payer"),
                user("payer"),
                List.of(),
                LocalDateTime.now(),
                "pending"));
    assertEquals(6640.00, expense.getAmountInCurrency(CurrencyType.INR, () -> rates));
  }

  private static User user(String username) {
    return UserFactory.create(
        UUID.randomUUID(), username, "hash", "First", "Last", List.of());
  }
}
