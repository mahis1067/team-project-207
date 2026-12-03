package app_business_rules.login;

import entities.users.CurrencyType;
import java.util.UUID;

/**
 * Contains the result of a successful login.
 */
public class LoginOutputData {

    private final UUID userId;
    private final String username;
    private final CurrencyType currencyType;

    /**
     * Constructs login output data.
     *
     * @param userId the authenticated user's ID
     * @param username the authenticated username
     */
    public LoginOutputData(UUID userId, String username) {
        this(userId, username, CurrencyType.USD);
    }

    /**
     * Constructs login output data with the user's preferred currency.
     *
     * @param userId the authenticated user's ID
     * @param username the authenticated username
     * @param currencyType the authenticated user's preferred currency
     */
    public LoginOutputData(UUID userId, String username, CurrencyType currencyType) {
        this.userId = userId;
        this.username = username;
        this.currencyType = java.util.Objects.requireNonNull(currencyType, "currencyType");
    }

    /**
     * Returns the authenticated user's ID.
     *
     * @return the user ID
     */
    public UUID getUserId() {
        return userId;
    }

    /**
     * Returns the authenticated username.
     *
     * @return the username
     */
    public String getUsername() {
        return username;
    }

    /** Returns the authenticated user's preferred currency. */
    public CurrencyType getCurrencyType() {
        return currencyType;
    }
}
