package entities.expenses;

import entities.users.CurrencyType;
import java.math.BigDecimal;
import java.util.Map;

/** Provides exchange rates expressed as units of currency per USD. */
@FunctionalInterface
public interface ExchangeRatesProvider {

  /** Loads current USD-based exchange rates. */
  Map<CurrencyType, BigDecimal> getUsdRates();
}
