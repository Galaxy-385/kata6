
package software.ulpgc.katas.infrastructure;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import software.ulpgc.katas.architecture.Person;
import software.ulpgc.katas.architecture.PersonStore;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;

public class RandomPersonStore implements PersonStore {
    private static final String API_URL = "https://randomuser.me/api/";

    private final HttpClient client;
    private final AtomicInteger idGenerator;
    private final ConcurrentMap<Integer, Person> people;

    public RandomPersonStore() {
        this.client = HttpClient.newHttpClient();
        this.idGenerator = new AtomicInteger(1);
        this.people = new ConcurrentHashMap<>();
    }

    @Override
    public Optional<Person> load(int id) {
        return Optional.ofNullable(people.get(id));
    }

    @Override
    public List<Person> loadAll() {
        return loadAll(20);
    }

    public List<Person> loadAll(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("Count cannot be negative");
        }

        if (count == 0) {
            return List.of();
        }

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(API_URL + "?results=" + count))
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

            JsonArray results = JsonParser.parseString(response.body())
                    .getAsJsonObject()
                    .getAsJsonArray("results");

            if (results.size() != count) {
                throw new RuntimeException(
                        "Random User API returned an unexpected number of people"
                );
            }

            List<Person> loadedPeople = new ArrayList<>();

            for (int i = 0; i < results.size(); i++) {
                Person person = personFrom(
                        idGenerator.getAndIncrement(),
                        results.get(i).getAsJsonObject()
                );

                people.put(person.id(), person);
                loadedPeople.add(person);
            }

            return loadedPeople;
        } catch (IOException e) {
            throw new RuntimeException("Could not retrieve random people", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Random User request was interrupted", e);
        }
    }

    private Person personFrom(int id, JsonObject result) {
        JsonObject name = result.getAsJsonObject("name");

        String fullName = name.get("first").getAsString()
                + " "
                + name.get("last").getAsString();

        LocalDate birthday = LocalDate.parse(
                result.getAsJsonObject("dob")
                        .get("date")
                        .getAsString()
                        .substring(0, 10)
        );

        return new Person(
                id,
                fullName,
                birthday.atStartOfDay().toInstant(ZoneOffset.UTC)
        );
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
