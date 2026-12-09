package software.ulpgc.katas.infrastructure;

import software.ulpgc.katas.architecture.Person;
import software.ulpgc.katas.architecture.PersonStore;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

public class LoggingPersonStore implements PersonStore {
    private final PersonStore store;

    public LoggingPersonStore(PersonStore store) {
        this.store = store;
    }

    @Override
    public Optional<Person> load(int id) {
        System.out.println("Loading person with id: " + id);

        Optional<Person> person = store.load(id);

        System.out.println("Person loaded: " + person.isPresent());

        return person;
    }

    @Override
    public List<Person> loadAll() {
        System.out.println("Loading all people");

        List<Person> people = store.loadAll();

        System.out.println("People loaded: " + people.size());

        return people;
    }

    @Override
    public void add(Person person) {
        System.out.println("Adding person: " + person.id());

        store.add(person);

        System.out.println("Person added successfully");
    }

    @Override
    public void add(List<Person> people) {
        System.out.println("Adding " + people.size() + " people");

        store.add(people);

        System.out.println("People added successfully");
    }

    @Override
    public void close() throws IOException {
        store.close();
    }
}
