
package software.ulpgc.katas.infrastructure;

import software.ulpgc.katas.architecture.Person;
import software.ulpgc.katas.architecture.PersonStore;

import java.io.IOException;
import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MySqlPersonStore implements PersonStore {
    private static final String UPSERT_SQL = """
            INSERT INTO people (id, name, birthday)
            VALUES (?, ?, ?)
            ON DUPLICATE KEY UPDATE
                name = VALUES(name),
                birthday = VALUES(birthday)
            """;

    private static final String INIT = """
            CREATE TABLE IF NOT EXISTS people (
                id INT PRIMARY KEY,
                name VARCHAR(255) NOT NULL,
                birthday BIGINT NOT NULL
            )
            """;

    private final Connection connection;

    public MySqlPersonStore(String url, String user, String password) throws SQLException {
        this.connection = DriverManager.getConnection(
                "jdbc:mysql:" + url, user, password
        );
        this.initTables();
    }

    private void initTables() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(INIT);
        }
    }

    @Override
    public Optional<Person> load(int id) {
        String query = "SELECT * FROM people WHERE id = ?";

        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, id);

            try (ResultSet cursor = statement.executeQuery()) {
                return cursor.next()
                        ? Optional.of(personFrom(cursor))
                        : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public List<Person> loadAll() {
        String query = "SELECT * FROM people";

        try (Statement statement = connection.createStatement();
             ResultSet cursor = statement.executeQuery(query)) {

            List<Person> people = new ArrayList<>();

            while (cursor.next()) {
                people.add(personFrom(cursor));
            }

            return people;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void add(Person person) {
        add(List.of(person));
    }

    @Override
    public void add(List<Person> people) {
        if (people.isEmpty()) return;

        try {
            connection.setAutoCommit(false);

            try (PreparedStatement statement = connection.prepareStatement(UPSERT_SQL)) {
                for (Person person : people) {
                    bind(statement, person);
                    statement.addBatch();
                }

                statement.executeBatch();
            }

            connection.commit();
        } catch (SQLException e) {
            try {
                connection.rollback();
            } catch (SQLException rollbackException) {
                e.addSuppressed(rollbackException);
            }

            throw new RuntimeException(e);
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }
    }

    private void bind(PreparedStatement statement, Person person) throws SQLException {
        statement.setInt(1, person.id());
        statement.setString(2, person.name());
        statement.setLong(3, person.birthday().getEpochSecond());
    }

    private Person personFrom(ResultSet cursor) throws SQLException {
        return new Person(
                cursor.getInt("id"),
                cursor.getString("name"),
                Instant.ofEpochSecond(cursor.getLong("birthday"))
        );
    }

    @Override
    public void close() throws IOException {
        try {
            if (!connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            throw new IOException(e);
        }
    }
}
