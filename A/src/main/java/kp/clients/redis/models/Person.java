package kp.clients.redis.models;

import java.util.Arrays;
import java.util.List;

/**
 * The person.
 *
 * @param name        the name
 * @param born        date of birth
 * @param died        date of death
 * @param description the description
 */
public record Person(String name, int born, int died, String description) {

    /**
     * Creates the dataset.
     *
     * @return the list of persons
     */
    public static List<Person> createPeople() {
        return Arrays.asList(
                new Person("Marie Curie", 1867, 1934, """
                        Polish-French chemist and physicist.
                        The only person ever to win two Nobel prizes for two different sciences."""),
                new Person("Linus Pauling", 1901, 1994, """
                        American chemist and peace activist.
                        One of only two people to win two Nobel prizes in different fields
                        (chemistry and peace)."""),
                new Person("Freddie Mercury", 1946, 1991, """
                        British musician, best known as the lead singer of the rock band Queen.
                        """),
                new Person("Marie Fredriksson", 1958, 2019, """
                        Swedish multi-instrumentalist,
                        mainly known as the lead singer and keyboardist of the band Roxette."""),
                new Person("Paul Erdos", 1913, 1996, """
                        Hungarian mathematician, known for his eccentric personality
                        almost as much as his contributions to many different fields of mathematics."""),
                new Person("Maryam Mirzakhani", 1977, 2017, """
                        Iranian mathematician.
                        The first woman ever to win the Fields medal for her contributions to mathematics.
                        """),
                new Person("Masako Natsume", 1957, 1985, """
                        Japanese actress. She was very famous in Japan but was primarily known elsewhere
                        in the world for her portrayal of Tripitaka in the TV series Monkey.
                        """),
                new Person("Chaim Topol", 1935, 2023, """
                        Israeli actor and singer, usually credited simply as 'Topol'.
                        He was best known for his many appearances as Tevye in the musical Fiddler on the Roof.
                        """)
        );
    }
}