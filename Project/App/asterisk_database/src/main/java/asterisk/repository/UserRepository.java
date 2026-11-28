package asterisk.repository;

import asterisk.db.Database;
import asterisk.model.User;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserRepository {
    public List<User> findAll() throws SQLException {
        String sql = """
            SELECT id, username, first_name, last_name, extension, sip_password, display_name, enabled
            FROM users
            ORDER BY extension
        """;

        List<User> result = new ArrayList<>();

        try (Connection connection = Database.getConnection(); PreparedStatement preparedStatement = connection.prepareStatement(sql); ResultSet resultSet = preparedStatement.executeQuery()) {
            while (resultSet.next()) {
                result.add(map(resultSet));
            }
        }

        return result;
    }

    public void insert(User user) throws SQLException {
        String sql = """
            INSERT INTO users (username, first_name, last_name, extension, sip_password, display_name, enabled)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        """;

        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);

            try {
                insertUser(connection, user);
                upsertPjsip(connection, user);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public void update(User user) throws SQLException {
        String sql = """
            UPDATE users
            SET username=?, first_name=?, last_name=?, extension=?, sip_password=?, display_name=?, enabled=?
            WHERE id=?
        """;

        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);

            try {
                try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
                    preparedStatement.setString(1, user.getUsername());
                    preparedStatement.setString(2, user.getFirstName());
                    preparedStatement.setString(3, user.getLastName());
                    preparedStatement.setString(4, user.getExtension());
                    preparedStatement.setString(5, user.getSipPassword());
                    preparedStatement.setString(6, user.getDisplayName());
                    preparedStatement.setBoolean(7, user.isEnabled());
                    preparedStatement.setLong(8, user.getId());
                    preparedStatement.executeUpdate();
                }

                deletePjsip(connection, user.getExtension());
                upsertPjsip(connection, user);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public void delete(long id) throws SQLException {
        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);

            try {
                String ext;

                try (PreparedStatement preparedStatement = connection.prepareStatement(
                        "SELECT extension FROM users WHERE id=?"
                )) {
                    preparedStatement.setLong(1, id);

                    try (ResultSet resultSet = preparedStatement.executeQuery()) {
                        if (!resultSet.next()) {
                            return;
                        }

                        ext = resultSet.getString(1);
                    }
                }

                try (PreparedStatement preparedStatement = connection.prepareStatement(
                        "DELETE FROM users WHERE id=?"
                )) {
                    preparedStatement.setLong(1, id);
                    preparedStatement.executeUpdate();
                }

                deletePjsip(connection, ext);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    private void insertUser(Connection connection, User user) throws SQLException {
        String sql = """
            INSERT INTO users (username, first_name, last_name, extension, sip_password, display_name, enabled)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        """;

        try (PreparedStatement preparedStatement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preparedStatement.setString(1, user.getUsername());
            preparedStatement.setString(2, user.getFirstName());
            preparedStatement.setString(3, user.getLastName());
            preparedStatement.setString(4, user.getExtension());
            preparedStatement.setString(5, user.getSipPassword());
            preparedStatement.setString(6, user.getDisplayName());
            preparedStatement.setBoolean(7, user.isEnabled());
            preparedStatement.executeUpdate();

            try (ResultSet keys = preparedStatement.getGeneratedKeys()) {
                if (keys.next()) {
                    user.setId(keys.getLong(1));
                }
            }
        }
    }

    private void upsertPjsip(Connection connection, User user) throws SQLException {
        // AOR
        try (PreparedStatement preparedStatement = connection.prepareStatement("""
            INSERT INTO ps_aors (id, max_contacts, remove_existing)
            VALUES (?, 1, 'yes')
            ON CONFLICT (id) DO UPDATE SET max_contacts=EXCLUDED.max_contacts, remove_existing=EXCLUDED.remove_existing
        """)) {
            preparedStatement.setString(1, user.getExtension());
            preparedStatement.executeUpdate();
        }

        // Auth
        try (PreparedStatement preparedStatement = connection.prepareStatement("""
            INSERT INTO ps_auths (id, auth_type, username, password, realm)
            VALUES (?, 'userpass', ?, ?, 'asterisk')
            ON CONFLICT (id) DO UPDATE SET auth_type=EXCLUDED.auth_type, username=EXCLUDED.username, password=EXCLUDED.password, realm=EXCLUDED.realm
        """)) {
            preparedStatement.setString(1, "auth" + user.getExtension());
            preparedStatement.setString(2, user.getExtension());
            preparedStatement.setString(3, user.getSipPassword());
            preparedStatement.executeUpdate();
        }

        // Endpoint
        try (PreparedStatement preparedStatement = connection.prepareStatement("""
            INSERT INTO ps_endpoints (id, transport, aors, auth, context, disallow, allow, callerid)
            VALUES (?, 'transport-udp', ?, ?, 'internal', 'all', 'ulaw,alaw', ?)
            ON CONFLICT (id) DO UPDATE SET transport=EXCLUDED.transport, aors=EXCLUDED.aors, auth=EXCLUDED.auth, context=EXCLUDED.context, disallow=EXCLUDED.disallow, allow=EXCLUDED.allow, callerid=EXCLUDED.callerid
        """)) {
            preparedStatement.setString(1, user.getExtension());
            preparedStatement.setString(2, user.getExtension());
            preparedStatement.setString(3, "auth" + user.getExtension());
            preparedStatement.setString(4, user.getDisplayName() + " <" + user.getExtension() + ">");
            preparedStatement.executeUpdate();
        }
    }

    private void deletePjsip(Connection connection, String extension) throws SQLException {
        try (PreparedStatement preparedStatement = connection.prepareStatement(
                "DELETE FROM ps_endpoints WHERE id=?"
        )) {
            preparedStatement.setString(1, extension);
            preparedStatement.executeUpdate();
        }

        try (PreparedStatement preparedStatement = connection.prepareStatement(
                "DELETE FROM ps_auths WHERE id=?"
        )) {
            preparedStatement.setString(1, "auth" + extension);
            preparedStatement.executeUpdate();
        }

        try (PreparedStatement preparedStatement = connection.prepareStatement(
                "DELETE FROM ps_aors WHERE id=?"
        )) {
            preparedStatement.setString(1, extension);
            preparedStatement.executeUpdate();
        }
    }

    private User map(ResultSet resultSet) throws SQLException {
        return new User(resultSet.getLong("id"), resultSet.getString("username"), resultSet.getString("first_name"), resultSet.getString("last_name"), resultSet.getString("extension"), resultSet.getString("sip_password"), resultSet.getString("display_name"), resultSet.getBoolean("enabled"));
    }
}
