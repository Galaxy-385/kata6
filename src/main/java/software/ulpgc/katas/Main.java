package software.ulpgc.katas;

import software.ulpgc.katas.architecture.Person;
import software.ulpgc.katas.architecture.PersonStore;
import software.ulpgc.katas.infrastructure.LoggingPersonStore;
import software.ulpgc.katas.infrastructure.MySqlPersonStore;
import software.ulpgc.katas.infrastructure.RandomPersonStore;

import java.util.List;

public class Main {
    public static void main(String[] args) throws Exception {
        try (RandomPersonStore source = new RandomPersonStore();
             PersonStore target = new LoggingPersonStore(
                     new MySqlPersonStore(
                             "//localhost:3306/kata6",
                             "root",
                             "root"
                     )
             )) {

            List<Person> people = source.loadAll(5);

            target.add(people);

            List<Person> storedPeople = target.loadAll();

            System.out.println("Stored people:");
            storedPeople.forEach(System.out::println);
        }
    }
}
