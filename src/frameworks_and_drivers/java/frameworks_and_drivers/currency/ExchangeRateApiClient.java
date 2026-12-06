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

/**
 * Retrieves and caches USD-based rates from ExchangeRate-API.
 *
 * <p>Rates are fetched lazily on the first call to {@link #getUsdRates()} and cached in a
 * JVM-wide cache shared by all instances. The cache stays valid until the time the API reports
 * for its next scheduled update, after which the next call triggers a fresh request.
 *
 * <p>The API key is read from the {@value #API_KEY_ENV} environment variable.
 */
public final class ExchangeRateApiClient implements ExchangeRatesProvider {

  private static final String API_KEY_ENV = "EXCHANGERATE_API_KEY";
  private static final String ENDPOINT = "https://v6.exchangerate-api.com/v6/";
  private static final HttpClient HTTP_CLIENT =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
  private static final Object CACHE_LOCK = new Object();
  private static volatile RateCache rateCache;

  /**
   * Returns the latest exchange rates with USD as the base currency.
   *
   * <p>If a cached set of rates exists and has not yet expired, it is returned without any
   * network call. Otherwise, fresh rates are fetched from ExchangeRate-API and the cache is
   * replaced. This method is thread-safe: it uses double-checked locking so that concurrent
   * callers trigger at most one refresh.
   *
   * @return an unmodifiable map from each supported {@link CurrencyType} to the amount of that
   *     currency equivalent to one US dollar; always contains {@link CurrencyType#USD}
   * @throws IllegalStateException if the API key is not configured, the request fails or is
   *     interrupted, or the API response is invalid (see {@link #fetchRates()})
   */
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

  /**
   * Requests the latest USD-based rates from ExchangeRate-API and validates the response.
   *
   * <p>The response is checked to ensure that it is a JSON object with a {@code "success"}
   * result, a {@code "USD"} base code, a {@code conversion_rates} object, and a numeric
   * {@code time_next_update_unix} value that lies in the future. Only currencies declared in
   * {@link CurrencyType} are kept; currencies missing from the response are skipped. Every kept
   * rate must be a positive number, and the USD rate must be present.
   *
   * @return a {@link RateCache} holding the unmodifiable rates and the time (in epoch
   *     milliseconds) at which they expire
   * @throws IllegalStateException if the {@value #API_KEY_ENV} environment variable is unset or
   *     blank; if the HTTP request fails, is interrupted (the thread's interrupt flag is
   *     restored), or returns a non-200 status; or if the response body is not valid JSON, is
   *     not a JSON object, is unsuccessful, has a non-USD base, lacks conversion rates or a
   *     USD rate, contains an invalid or non-positive rate, or has a missing, invalid or
   *     already-expired next update time
   */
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

  /**
   * An immutable snapshot of exchange rates together with its expiry time.
   *
   * @param rates unmodifiable map from each {@link CurrencyType} to its amount per one US dollar
   * @param expiresAtMillis the time, in milliseconds since the Unix epoch, after which these
   *     rates are considered stale and must be refreshed
   */
  private record RateCache(Map<CurrencyType, BigDecimal> rates, long expiresAtMillis) {}
}
