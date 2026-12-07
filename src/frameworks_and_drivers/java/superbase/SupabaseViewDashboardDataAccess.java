package superbase;

import app_business_rules.view_dashboard.ViewDashboardDataAccessInterface;
import entities.expenses.Expense;
import entities.users.CurrencyType;
import entities.users.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Loads a user's expenses from Supabase for the dashboard. Reads the
 * one-to-one expense table, where each expense has a payer (paid_by) and
 * one other participant (other_participant_id).
 */
public final class SupabaseViewDashboardDataAccess
        implements ViewDashboardDataAccessInterface {

    /** Every expense the user paid for or takes part in, newest first. */
    private static final String SQL = "select e.id, e.description, "
            + "e.amount, e.created_at, e.status, e.amount_is_owed, "
            + "e.paid_by, p.username as payer_username, "
            + "p.first_name as payer_first, p.last_name as payer_last, "
            + "p.currency as payer_currency, "
            + "e.other_participant_id, o.username as other_username, "
            + "o.first_name as other_first, o.last_name as other_last, "
            + "o.currency as other_currency "
            + "from expenses e "
            + "join users p on p.id = e.paid_by "
            + "join users o on o.id = e.other_participant_id "
            + "where e.paid_by = ? or e.other_participant_id = ? "
            + "order by e.created_at desc";

    /** Provides database connections. */
    private final PostgresDataSource source;

    /**
     * Creates the data access.
     *
     * @param source provides database connections
     */
    public SupabaseViewDashboardDataAccess(PostgresDataSource source) {
        this.source = source;
    }

    @Override
    public List<Expense> findExpensesFor(UUID userId) {
        try (Connection connection = source.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL)) {
            statement.setObject(1, userId);
            statement.setObject(2, userId);
            List<Expense> expenses = new ArrayList<>();
            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    expenses.add(toExpense(row));
                }
            }
            return expenses;
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Unable to load the user's expenses.", exception);
        }
    }

    private static Expense toExpense(ResultSet row) throws SQLException {
        User payer = new User(
                row.getObject("paid_by", UUID.class),
                row.getString("payer_username"), null,
                row.getString("payer_first"), row.getString("payer_last"),
                new ArrayList<>(), CurrencyType.fromCode(row.getString("payer_currency")));
        User other = new User(
                row.getObject("other_participant_id", UUID.class),
                row.getString("other_username"), null,
                row.getString("other_first"), row.getString("other_last"),
                new ArrayList<>(), CurrencyType.fromCode(row.getString("other_currency")));

        LocalDateTime created = null;
        OffsetDateTime createdAt =
                row.getObject("created_at", OffsetDateTime.class);
        if (createdAt != null) {
            created = createdAt.withOffsetSameInstant(ZoneOffset.UTC)
                    .toLocalDateTime();
        }

        return new Expense(
                row.getObject("id", UUID.class),
                row.getString("description"),
                row.getBigDecimal("amount").doubleValue(),
                payer,
                payer,
                List.of(payer, other),
                created,
                row.getString("status"),
                row.getBoolean("amount_is_owed"));
    }
}
