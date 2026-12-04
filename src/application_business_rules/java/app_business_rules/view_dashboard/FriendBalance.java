package app_business_rules.view_dashboard;

/**
 * How much one friend and the user owe each other overall.
 *
 * @param name the friend's name
 * @param amount positive if the friend owes the user, negative if the
 *               user owes the friend
 */
public record FriendBalance(String name, double amount) {
}
