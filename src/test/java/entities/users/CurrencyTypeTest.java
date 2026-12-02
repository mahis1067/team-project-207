package entities.users;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CurrencyTypeTest {

  @Test
  void formatsSymbolWithIsoCode() {
    assertEquals("$0.00 USD", CurrencyType.USD.formatAmount(0));
    assertTrue(CurrencyType.MXN.formatAmount(123.45).endsWith(" MXN"));
  }

  @Test
  void formatsCodesForCurrenciesWithoutKnownSymbols() {
    assertEquals("0.00 XDR", CurrencyType.XDR.formatAmount(0));
  }
}
