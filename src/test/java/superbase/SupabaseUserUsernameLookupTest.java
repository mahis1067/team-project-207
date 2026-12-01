package superbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Tests username lookup without requiring a live database. */
class SupabaseUserUsernameLookupTest {

    @Test
    void findsUsernameById() throws SQLException {
        Fixture fixture = new Fixture();
        UUID userId = UUID.randomUUID();

        assertEquals(Optional.of("alice"),
                fixture.dao().findUsernameById(userId));

        assertEquals("select username from users where id = ?",
                fixture.sql);
        assertEquals(1, fixture.parameterIndex);
        assertEquals(userId, fixture.boundUserId);
        assertEquals("username", fixture.requestedColumn);
        assertTrue(fixture.resultSetClosed);
        assertTrue(fixture.statementClosed);
        assertTrue(fixture.connectionClosed);
    }

    @Test
    void missingUserReturnsEmpty() throws SQLException {
        Fixture fixture = new Fixture();
        fixture.rowExists = false;

        assertEquals(Optional.empty(),
                fixture.dao().findUsernameById(UUID.randomUUID()));

        assertTrue(fixture.resultSetClosed);
        assertTrue(fixture.statementClosed);
        assertTrue(fixture.connectionClosed);
    }

    @Test
    void sqlFailurePropagatesAndClosesResources() {
        Fixture fixture = new Fixture();
        fixture.failure = new SQLException("Lookup failed.");

        SQLException error = assertThrows(SQLException.class,
                () -> fixture.dao().findUsernameById(
                        UUID.randomUUID()));

        assertEquals(fixture.failure, error);
        assertTrue(fixture.statementClosed);
        assertTrue(fixture.connectionClosed);
    }

    @Test
    void nullUserIdRejectedBeforeConnection() {
        Fixture fixture = new Fixture();

        assertThrows(NullPointerException.class,
                () -> fixture.dao().findUsernameById(null));

        assertFalse(fixture.connectionOpened);
    }

    private static final class Fixture {
        private String sql;
        private int parameterIndex;
        private UUID boundUserId;
        private String requestedColumn;
        private boolean rowExists = true;
        private boolean connectionOpened;
        private boolean connectionClosed;
        private boolean statementClosed;
        private boolean resultSetClosed;
        private SQLException failure;

        SupabaseUserDao dao() {
            PostgresDataSource source = new PostgresDataSource() {
                @Override
                public Connection getConnection() {
                    connectionOpened = true;
                    return connection();
                }
            };
            return new SupabaseUserDao(source);
        }

        Connection connection() {
            return (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[] {Connection.class},
                    (proxy, method, args) -> {
                        return switch (method.getName()) {
                            case "prepareStatement" -> {
                                sql = (String) args[0];
                                yield statement();
                            }
                            case "close" -> {
                                connectionClosed = true;
                                yield null;
                            }
                            default -> throw new
                                    UnsupportedOperationException(
                                            method.getName());
                        };
                    });
        }

        PreparedStatement statement() {
            return (PreparedStatement) Proxy.newProxyInstance(
                    PreparedStatement.class.getClassLoader(),
                    new Class<?>[] {PreparedStatement.class},
                    (proxy, method, args) -> {
                        return switch (method.getName()) {
                            case "setObject" -> {
                                parameterIndex = (Integer) args[0];
                                boundUserId = (UUID) args[1];
                                yield null;
                            }
                            case "executeQuery" -> {
                                if (failure != null) {
                                    throw failure;
                                }
                                yield resultSet();
                            }
                            case "close" -> {
                                statementClosed = true;
                                yield null;
                            }
                            default -> throw new
                                    UnsupportedOperationException(
                                            method.getName());
                        };
                    });
        }

        ResultSet resultSet() {
            return (ResultSet) Proxy.newProxyInstance(
                    ResultSet.class.getClassLoader(),
                    new Class<?>[] {ResultSet.class},
                    (proxy, method, args) -> {
                        return switch (method.getName()) {
                            case "next" -> rowExists;
                            case "getString" -> {
                                requestedColumn = (String) args[0];
                                yield "alice";
                            }
                            case "close" -> {
                                resultSetClosed = true;
                                yield null;
                            }
                            default -> throw new
                                    UnsupportedOperationException(
                                            method.getName());
                        };
                    });
        }
    }
}
