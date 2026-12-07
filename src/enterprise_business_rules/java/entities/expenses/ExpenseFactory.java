package entities.expenses;

import entities.users.CurrencyType;
import frameworks_and_drivers.currency.ExchangeRateApiClient;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Objects;

/** Creates expense entities from persisted or application-provided data. */
public final class ExpenseFactory {

  private ExpenseFactory() {
  }

  /**
   * Creates an expense from its details, converting the payer's currency to USD.
   *
   * @param details the expense fields
   * @return the constructed expense
   */
  public static Expense create(final ExpenseDetails details) {
    return create(details, new ExchangeRateApiClient());
  }

  /**
   * Creates an expense from its details using the payer's preferred currency as input.
   *
   * @param details the expense fields
   * @param ratesProvider current rates based on USD
   * @return the constructed expense with its amount stored in USD
   */
  public static Expense create(
          final ExpenseDetails details, final ExchangeRatesProvider ratesProvider) {
    return create(details, ratesProvider, false);
  }

  /** Creates a one-to-one expense whose amount is the share owed in the payer's currency. */
  public static Expense createWithAmountOwed(final ExpenseDetails details) {
    return create(details, new ExchangeRateApiClient(), true);
  }

  private static Expense create(final ExpenseDetails details,
                                final ExchangeRatesProvider ratesProvider, boolean amountIsOwed) {
    Objects.requireNonNull(details, "details");
    Objects.requireNonNull(details.payer(), "payer");
    double amountUsd =
            convertAmount(details.amount(), details.payer().getCurrencyType(), CurrencyType.USD,
                    ratesProvider);
    return new Expense(
            details.expenseId(),
            details.description(),
            amountUsd,
            details.createdBy(),
            details.payer(),
            details.participants(),
            details.dateCreated(),
            details.statusAll(),
            amountIsOwed);
  }

  /**
   * Converts an amount using the API's USD-based rates and rounds to cents.
   *
   * @param amount the amount to convert
   * @param from source currency
   * @param to target currency
   * @return the converted amount rounded to two decimal places
   */
  public static double convertAmount(
          final double amount, final CurrencyType from, final CurrencyType to) {
    return convertAmount(amount, from, to, new ExchangeRateApiClient());
  }

  /**
   * Converts an amount using supplied USD-based rates and rounds to cents.
   *
   * @param amount the amount to convert
   * @param from source currency
   * @param to target currency
   * @param ratesProvider current rates based on USD
   * @return the converted amount rounded to two decimal places
   */
  public static double convertAmount(
          final double amount,
          final CurrencyType from,
          final CurrencyType to,
          final ExchangeRatesProvider ratesProvider) {
    if (!Double.isFinite(amount) || amount < 0) {
      throw new IllegalArgumentException("Amount must be finite and non-negative.");
    }
    Objects.requireNonNull(from, "from");
    Objects.requireNonNull(to, "to");
    Objects.requireNonNull(ratesProvider, "ratesProvider");
    if (from == to) {
      return BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    Map<CurrencyType, BigDecimal> rates = ratesProvider.getUsdRates();
    BigDecimal fromRate = rates.get(from);
    BigDecimal toRate = rates.get(to);
    if (fromRate == null || fromRate.signum() <= 0) {
      throw new IllegalStateException("No valid exchange rate is available for " + from + ".");
    }
    if (toRate == null || toRate.signum() <= 0) {
      throw new IllegalStateException("No valid exchange rate is available for " + to + ".");
    }
    BigDecimal amountUsd = BigDecimal.valueOf(amount).divide(fromRate, 12, RoundingMode.HALF_UP);
    return amountUsd.multiply(toRate).setScale(2, RoundingMode.HALF_UP).doubleValue();
  }
}
