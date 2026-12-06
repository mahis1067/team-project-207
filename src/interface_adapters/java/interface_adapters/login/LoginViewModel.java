package interface_adapters.login;

import entities.users.CurrencyType;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.UUID;

/**
 * Stores the login result for the view.
 */
public class LoginViewModel {

    /** Property name fired whenever the state changes. */
    public static final String STATE = "state";

    /** Notifies listeners when the state changes. */
    private final PropertyChangeSupport support =
            new PropertyChangeSupport(this);

    private UUID userId;
    private String username;
    private String fullName;
    private CurrencyType currencyType = CurrencyType.USD;
    private String errorMessage;
    private boolean successful;

    /**
     * Updates the state after successful login.
     *
     * @param userId the authenticated user's ID
     * @param username the authenticated username
     */
    public void setSuccess(UUID userId, String username) {
        setSuccess(userId, username, CurrencyType.USD);
    }

    /**
     * Updates the state after successful login.
     *
     * @param userId the authenticated user's ID
     * @param username the authenticated username
     * @param currencyType the authenticated user's preferred currency
     */
    public void setSuccess(UUID userId, String username, CurrencyType currencyType) {
        setSuccess(userId, username, "Unknown user", currencyType);
    }

    /** Updates the state after successful login with the user's full name. */
    public void setSuccess(
            UUID userId, String username, String fullName, CurrencyType currencyType) {
        this.userId = userId;
        this.username = username;
        this.fullName = fullName == null || fullName.isBlank() ? "Unknown user" : fullName;
        this.currencyType = java.util.Objects.requireNonNull(currencyType, "currencyType");
        this.errorMessage = null;
        this.successful = true;
        support.firePropertyChange(STATE, null, this);
    }

    /**
     * Updates the state after failed login.
     *
     * @param errorMessage the failure message
     */
    public void setError(String errorMessage) {
        this.userId = null;
        this.username = null;
        this.fullName = null;
        this.currencyType = CurrencyType.USD;
        this.errorMessage = errorMessage;
        this.successful = false;
        support.firePropertyChange(STATE, null, this);
    }

    /**
     * Registers a listener that is notified when the state changes.
     *
     * @param listener the listener to add
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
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

    /** Returns the authenticated user's full name. */
    public String getFullName() {
        return fullName;
    }

    /** Returns the authenticated user's preferred currency. */
    public CurrencyType getCurrencyType() {
        return currencyType;
    }

    /**
     * Returns the latest login error.
     *
     * @return the error message, or null
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    /**
     * Returns whether login was successful.
     *
     * @return true if login succeeded
     */
    public boolean isSuccessful() {
        return successful;
    }
}

