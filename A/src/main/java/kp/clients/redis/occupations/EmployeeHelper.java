package kp.clients.redis.occupations;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.JsonNode;

import java.lang.invoke.MethodHandles;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * The helper class for employee.
 */
public class EmployeeHelper {
    public static final Function<Employee, String> CITY_COUNTRY_FUN =
            employee -> employee.city() + ", " + employee.country();
    public static final Function<Employee, String> FULL_NAME_FUN =
            employee -> employee.firstName() + " " + employee.lastName();
    public static final BiFunction<JsonNode, String, String> NODE_TO_STRING = (node, name) ->
            node.has(name) ? node.get(name).asString() : "";
    public static final String MALE_LABEL = "Male";
    public static final String FEMALE_LABEL = "Female";

    /**
     * Generates a realistic mock dataset containing 32 localized corporate employees.
     * Occupations are diverse variations of the target search groups.
     *
     * @return the list of employees
     */
    static List<Employee> createEmployeesDataset() {
        return List.of(
                /*
                 * 7 from Great Britain
                 */
                new Employee("John", "Doe", "Defense Attorney", "Great Britain", "London"),
                new Employee("Richard", "Miles", "Quantum Physicist", "Great Britain", "Manchester"),
                new Employee("Jane", "Smeaton", "Orchestra Violinist", "Great Britain", "Edinburgh"),
                new Employee("Sarah", "Higgins", "General Practitioner", "Great Britain", "Birmingham"),
                new Employee("Thomas", "Sterling", "Retail Trader", "Great Britain", "London"),
                new Employee("Emily", "Watson", "Corporate Solicitor", "Great Britain", "Bristol"),
                new Employee("Oliver", "Smith", "Boutique Merchant", "Great Britain", "Leeds"),
                /*
                 * 7 from France
                 */
                new Employee("Pierre", "Dupont", "Molecular Biologist", "France", "Paris"),
                new Employee("Jean", "Martin", "Retail Shopkeeper", "France", "Lyon"),
                new Employee("Marie", "Lefebvre", "Opera Singer", "France", "Marseille"),
                new Employee("Lucas", "Bernard", "Cardiologist", "France", "Bordeaux"),
                new Employee("Chloé", "Petit", "Legal Consultant", "France", "Paris"),
                new Employee("Amélie", "Dubois", "Astrophysicist", "France", "Toulouse"),
                new Employee("Sophie", "Laurent", "Symphony Cellist", "France", "Nice"),
                /*
                 * 6 from Germany
                 */
                new Employee("Hans", "Müller", "Research Chemist", "Germany", "Berlin"),
                new Employee("Schmidt", "Schneider", "Wholesale Importer", "Germany", "Munich"),
                new Employee("Anna", "Fischer", "Jazz Pianist", "Germany", "Hamburg"),
                new Employee("Wolfgang", "Weber", "Medical Doctor", "Germany", "Frankfurt"),
                new Employee("Julia", "Wagner", "Defense Attorney", "Germany", "Cologne"),
                new Employee("Klaus", "Becker", "Symphony Conductor", "Germany", "Stuttgart"),
                /*
                 * 6 from Spain
                 */
                new Employee("Pedro", "García", "Data Scientist", "Spain", "Madrid"),
                new Employee("María", "Rodríguez", "Boutique Owner", "Spain", "Barcelona"),
                new Employee("Carlos", "Martínez", "Rock Guitarist", "Spain", "Valencia"),
                new Employee("Ana", "Sánchez", "Orthopedic Surgeon", "Spain", "Seville"),
                new Employee("Luis", "Pérez", "Corporate Prosecutor", "Spain", "Madrid"),
                new Employee("Carmen", "Gómez", "E-commerce Vendor", "Spain", "Bilbao"),
                /*
                 * 6 from Italy
                 */
                new Employee("Giovanni", "Rossi", "Geneticist", "Italy", "Rome"),
                new Employee("Bianchi", "Ferrari", "Commercial Dealer", "Italy", "Milan"),
                new Employee("Francesca", "Russo", "Songwriter", "Italy", "Naples"),
                new Employee("Antonio", "Colombo", "Clinical Neurologist", "Italy", "Florence"),
                new Employee("Elena", "Ricci", "Barrister", "Italy", "Rome"),
                new Employee("Marco", "Marino", "Notary Public", "Italy", "Venice")
        );
    }
}
