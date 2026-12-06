package app_business_rules.view_dashboard;

import entities.expenses.Expense;
import entities.users.User;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Calculates the logged-in user's dashboard from their expenses. */
public final class ViewDashboardInteractor
        implements ViewDashboardInputBoundary {

    /** How many expenses the "Recent expenses" list shows. */
    private static final int RECENT_LIMIT = 5;
    /** Cents in a dollar, used for rounding. */
    private static final double CENTS = 100.0;
    /** Statuses that no longer count towards what anyone owes. */
    private static final Set<String> SETTLED = Set.of("paid", "denied");

    /** Loads the user's expenses. */
    private final ViewDashboardDataAccessInterface dataAccess;
    /** Receives the calculated dashboard. */
    private final ViewDashboardOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param dataAccess loads the user's expenses
     * @param presenter receives the calculated dashboard
     */
    public ViewDashboardInteractor(ViewDashboardDataAccessInterface dataAccess,
                                   ViewDashboardOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute(ViewDashboardInputData input) {
        if (input == null || input.userId() == null) {
            presenter.prepareFailView("Log in to see your dashboard.");
            return;
        }
        UUID me = input.userId();

        List<Expense> expenses;
        try {
            expenses = dataAccess.findExpensesFor(me);
        } catch (IllegalStateException exception) {
            presenter.prepareFailView("Unable to load your expenses.");
            return;
        }

        double youOwe = 0;
        double owedToYou = 0;
        Map<UUID, Double> perFriend = new LinkedHashMap<>();
        Map<UUID, String> names = new LinkedHashMap<>();

        for (Expense expense : expenses) {
            List<User> people = expense.getParticipants();
            if (isSettled(expense) || people.isEmpty()) {
                continue;
            }
            double share = expense.getAmount() / people.size();
            User payer = expense.getPayer();

            if (payer.getUserId().equals(me)) {
                // I paid: everyone else owes me their share.
                for (User person : people) {
                    if (!person.getUserId().equals(me)) {
                        owedToYou += share;
                        addToFriend(perFriend, names, person, share);
                    }
                }
            } else if (includes(people, me)) {
                // Someone else paid: I owe them my share.
                youOwe += share;
                addToFriend(perFriend, names, payer, -share);
            }
        }

        List<FriendBalance> balances = new ArrayList<>();
        for (Map.Entry<UUID, Double> entry : perFriend.entrySet()) {
            double amount = roundToCents(entry.getValue());
            if (amount != 0) {
                balances.add(new FriendBalance(names.get(entry.getKey()),
                        amount));
            }
        }

        List<RecentExpense> recent = expenses.stream()
                .sorted(Comparator.comparing(Expense::getDateCreated,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(RECENT_LIMIT)
                .map(expense -> {
                    User payer = expense.getPayer();
                    User other = expense.getParticipants().stream()
                            .filter(person -> !person.getUserId().equals(payer.getUserId()))
                            .findFirst().orElse(payer);
                    return new RecentExpense(expense.getDescription(),
                            nameOf(payer, me), expense.getAmount(), expense.getDateCreated(),
                            payer.getCurrencyType(), other.getCurrencyType());
                })
                .toList();

        List<RecentExpense> expensesToPay = expenses.stream()
                .filter(expense -> "confirmed".equalsIgnoreCase(expense.getStatusAll()))
                .filter(expense -> !expense.getPayer().getUserId().equals(me)
                        && includes(expense.getParticipants(), me))
                .sorted(Comparator.comparing(Expense::getDateCreated,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(expense -> {
                    User payer = expense.getPayer();
                    User other = expense.getParticipants().stream()
                            .filter(person -> !person.getUserId().equals(payer.getUserId()))
                            .findFirst().orElse(payer);
                    return new RecentExpense(expense.getDescription(),
                            nameOf(payer, me), expense.getAmount(), expense.getDateCreated(),
                            payer.getCurrencyType(), other.getCurrencyType());
                })
                .toList();

        List<RecentExpense> expensesCreated = expenses.stream()
                .filter(expense -> expense.getPayer().getUserId().equals(me))
                .filter(expense -> !isSettled(expense))
                .sorted(Comparator.comparing(Expense::getDateCreated,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(expense -> {
                    User payer = expense.getPayer();
                    User other = expense.getParticipants().stream()
                            .filter(person -> !person.getUserId().equals(payer.getUserId()))
                            .findFirst().orElse(payer);
                    return new RecentExpense(expense.getDescription(),
                            nameOf(payer, me), expense.getAmount(), expense.getDateCreated(),
                            payer.getCurrencyType(), other.getCurrencyType(),
                            expense.getExpenseId(), other.getUserId(), expense.getStatusAll(),
                            nameOf(other, me));
                })
                .toList();

        presenter.prepareSuccessView(new ViewDashboardOutputData(
                roundToCents(youOwe),
                roundToCents(owedToYou),
                roundToCents(owedToYou - youOwe),
                balances,
                recent,
                expensesToPay,
                expensesCreated));
    }

    private static boolean isSettled(Expense expense) {
        String status = expense.getStatusAll();
        return status != null
                && SETTLED.contains(status.toLowerCase(Locale.ROOT));
    }

    private static boolean includes(List<User> people, UUID userId) {
        for (User person : people) {
            if (person.getUserId().equals(userId)) {
                return true;
            }
        }
        return false;
    }

    private static void addToFriend(Map<UUID, Double> perFriend,
                                    Map<UUID, String> names,
                                    User friend, double amount) {
        perFriend.merge(friend.getUserId(), amount, Double::sum);
        names.putIfAbsent(friend.getUserId(), nameOf(friend, null));
    }

    private static String nameOf(User user, UUID me) {
        if (user.getUserId().equals(me)) {
            return "You";
        }
        return user.getFullName();
    }

    private static double roundToCents(double value) {
        return Math.round(value * CENTS) / CENTS;
    }
}
