
package software.ulpgc.katas.infrastructure;

import software.ulpgc.katas.architecture.Person;
import software.ulpgc.katas.architecture.PersonStore;

import java.io.File;
import java.io.IOException;
import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqlitePersonStore implements PersonStore {
    private static final String ADD_PERSON = """
            INSERT INTO people (id, name, birthday)
            VALUES (?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                name = excluded.name,
                birthday = excluded.birthday
            """;

    private final Connection connection;

    public static PersonStore createWith(File file) throws SQLException {
        return new SqlitePersonStore(file);
    }

    private SqlitePersonStore(File file) throws SQLException {
        connection = DriverManager.getConnection(
                "jdbc:sqlite:" + file.getAbsolutePath()
        );
        initTables();
    }

    private void initTables() throws SQLException {
        String query = """
                CREATE TABLE IF NOT EXISTS people (
                    id INTEGER PRIMARY KEY,
                    name TEXT NOT NULL,
                    birthday INTEGER NOT NULL
                )
                """;

        try (Statement statement = connection.createStatement()) {
            statement.execute(query);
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

        try (PreparedStatement statement = connection.prepareStatement(ADD_PERSON)) {
            for (Person person : people) {
                statement.setInt(1, person.id());
                statement.setString(2, person.name());
                statement.setLong(3, person.birthday().getEpochSecond());
                statement.addBatch();
            }

            statement.executeBatch();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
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
            connection.close();
        } catch (SQLException e) {
            throw new IOException(e);
        }
    }
}
