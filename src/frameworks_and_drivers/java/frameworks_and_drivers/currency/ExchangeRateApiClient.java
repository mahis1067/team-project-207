package frameworks_and_drivers.currency;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import entities.expenses.ExchangeRatesProvider;
import entities.users.CurrencyType;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/** Retrieves and caches USD-based rates from ExchangeRate-API. */
public final class ExchangeRateApiClient implements ExchangeRatesProvider {

  private static final String API_KEY_ENV = "EXCHANGERATE_API_KEY";
  private static final String ENDPOINT = "https://v6.exchangerate-api.com/v6/";
  private static final HttpClient HTTP_CLIENT =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
  private static final Object CACHE_LOCK = new Object();
  private static volatile RateCache rateCache;

  @Override
  public Map<CurrencyType, BigDecimal> getUsdRates() {
    RateCache cached = rateCache;
    if (cached != null && System.currentTimeMillis() < cached.expiresAtMillis()) {
      return cached.rates();
    }

    synchronized (CACHE_LOCK) {
      cached = rateCache;
      if (cached != null && System.currentTimeMillis() < cached.expiresAtMillis()) {
        return cached.rates();
      }
      RateCache updated = fetchRates();
      rateCache = updated;
      return updated.rates();
    }
  }

  private RateCache fetchRates() {
    String apiKey = System.getenv(API_KEY_ENV);
    if (apiKey == null || apiKey.isBlank()) {
      throw new IllegalStateException(
          "Set the EXCHANGERATE_API_KEY environment variable to convert currencies.");
    }

    String encodedKey = URLEncoder.encode(apiKey, StandardCharsets.UTF_8);
    URI uri = URI.create(ENDPOINT + encodedKey + "/latest/USD");
    HttpRequest request =
        HttpRequest.newBuilder(uri)
            .timeout(Duration.ofSeconds(15))
            .GET()
            .build();

    final HttpResponse<String> response;
    try {
      response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    } catch (IOException exception) {
      throw new IllegalStateException("Unable to retrieve currency exchange rates.", exception);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Currency exchange rate request was interrupted.", exception);
    }
    if (response.statusCode() != 200) {
      throw new IllegalStateException(
          "Currency exchange API returned HTTP " + response.statusCode() + ".");
    }

    final JsonElement root;
    try {
      root = JsonParser.parseString(response.body());
    } catch (JsonParseException exception) {
      throw new IllegalStateException("Currency exchange API returned invalid JSON.", exception);
    }
    if (root == null || !root.isJsonObject()) {
      throw new IllegalStateException("Currency exchange API returned a non-object response.");
    }
    JsonObject payload = root.getAsJsonObject();
    JsonElement result = payload.get("result");
    if (result == null
        || !result.isJsonPrimitive()
        || !result.getAsJsonPrimitive().isString()
        || !"success".equals(result.getAsString())) {
      throw new IllegalStateException("Currency exchange API did not return a successful result.");
    }
    JsonElement baseCode = payload.get("base_code");
    if (baseCode == null
        || !baseCode.isJsonPrimitive()
        || !baseCode.getAsJsonPrimitive().isString()
        || !"USD".equals(baseCode.getAsString())) {
      throw new IllegalStateException("Currency exchange API returned a non-USD base rate.");
    }

    JsonElement ratesElement = payload.get("conversion_rates");
    if (ratesElement == null || !ratesElement.isJsonObject()) {
      throw new IllegalStateException("Currency exchange API response is missing conversion rates.");
    }
    JsonObject ratesJson = ratesElement.getAsJsonObject();
    Map<CurrencyType, BigDecimal> rates = new EnumMap<>(CurrencyType.class);
    for (CurrencyType currency : CurrencyType.values()) {
      JsonElement rate = ratesJson.get(currency.getCode());
      if (rate == null || !rate.isJsonPrimitive()) {
        continue;
      }
      BigDecimal numericRate;
      try {
        numericRate = rate.getAsBigDecimal();
      } catch (NumberFormatException exception) {
        throw new IllegalStateException(
            "Currency exchange API returned an invalid rate for " + currency.getCode() + ".",
            exception);
      }
      if (numericRate.signum() <= 0) {
        throw new IllegalStateException(
            "Currency exchange API returned a non-positive rate for " + currency.getCode() + ".");
      }
      rates.put(currency, numericRate);
    }
    if (!rates.containsKey(CurrencyType.USD)) {
      throw new IllegalStateException("Currency exchange API response is missing USD.");
    }

    JsonElement nextUpdate = payload.get("time_next_update_unix");
    if (nextUpdate == null
        || !nextUpdate.isJsonPrimitive()
        || !nextUpdate.getAsJsonPrimitive().isNumber()) {
      throw new IllegalStateException("Currency exchange API response is missing its next update.");
    }
    long expiresAtMillis;
    try {
      expiresAtMillis = nextUpdate.getAsLong() * 1000L;
    } catch (NumberFormatException exception) {
      throw new IllegalStateException(
          "Currency exchange API returned an invalid next update time.", exception);
    }
    if (expiresAtMillis <= System.currentTimeMillis()) {
      throw new IllegalStateException("Currency exchange API returned expired rates.");
    }

    return new RateCache(
        Collections.unmodifiableMap(rates),
        expiresAtMillis);
  }

  private record RateCache(Map<CurrencyType, BigDecimal> rates, long expiresAtMillis) {}
}
