
package app_business_rules.signup;

import entities.users.CurrencyType;

/** Input data for the sign-up use case. */
public class SignUpInputData {

    private final String username;
    private final String password;
    private final String firstName;
    private final String lastName;
    private final CurrencyType currencyType;

    /**
     * Creates the input data for signing up.
     *
     * @param username the requested username
     * @param password the plain-text password
     * @param firstName the user's first name
     * @param lastName the user's last name
     */
    public SignUpInputData(String username, String password,
                           String firstName, String lastName) {
        this(username, password, firstName, lastName, CurrencyType.USD);
    }

    /**
     * Creates the input data for signing up with a preferred currency.
     *
     * @param username the requested username
     * @param password the plain-text password
     * @param firstName the user's first name
     * @param lastName the user's last name
     * @param currencyType the user's preferred currency
     */
    public SignUpInputData(String username, String password,
                           String firstName, String lastName,
                           CurrencyType currencyType) {
        this.username = username;
        this.password = password;
        this.firstName = firstName;
        this.lastName = lastName;
        this.currencyType = currencyType;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public CurrencyType getCurrencyType() {
        return currencyType;
    }
}
