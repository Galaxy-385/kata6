package software.ulpgc.katas.infrastructure;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import software.ulpgc.katas.architecture.Person;
import software.ulpgc.katas.architecture.PersonStore;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

public class RandomPersonStore implements PersonStore {
    private static final String API_URL = "https://randomuser.me/api/";

    private static final AtomicInteger ID_GENERATOR = new AtomicInteger(1);

    private final HttpClient client;

    public RandomPersonStore() {
        this.client = HttpClient.newHttpClient();
    }

    @Override
    public Optional<Person> load(int id) {
        return Optional.of(randomPerson(id));
    }

    @Override
    public List<Person> loadAll() {
        return loadAll(20);
    }

    public List<Person> loadAll(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("Count cannot be negative");
        }

        List<Person> people = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            people.add(randomPerson(ID_GENERATOR.getAndIncrement()));
        }

        return people;
    }

    private Person randomPerson(int id) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(API_URL))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() != 200) {
                throw new RuntimeException(
                        "Random User API returned status " + response.statusCode()
                );
            }

            JsonObject result = JsonParser.parseString(response.body())
                    .getAsJsonObject()
                    .getAsJsonArray("results")
                    .get(0)
                    .getAsJsonObject();

            String name = result.getAsJsonObject("name")
                    .get("first").getAsString()
                    + " "
                    + result.getAsJsonObject("name")
                    .get("last").getAsString();

            LocalDate birthday = LocalDate.parse(
                    result.getAsJsonObject("dob").get("date")
                            .getAsString().substring(0, 10)
            );

            return new Person(
                    id,
                    name,
                    birthday.atStartOfDay().toInstant(ZoneOffset.UTC)
            );
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }

            throw new RuntimeException("Could not retrieve random person", e);
        }
    }

    @Override
    public void add(Person person) {
        throw new UnsupportedOperationException("RandomPersonStore is read-only");
    }

    @Override
    public void add(List<Person> people) {
        throw new UnsupportedOperationException("RandomPersonStore is read-only");
    }

    @Override
    public void close() {
    }
}
