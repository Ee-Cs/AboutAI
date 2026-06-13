package kp.clients.redis.services;

import ai.djl.huggingface.translator.TextEmbeddingTranslatorFactory;
import ai.djl.repository.zoo.Criteria;
import ai.djl.repository.zoo.ZooModel;
import ai.djl.training.util.ProgressBar;
import kp.clients.redis.models.Capsule;
import kp.clients.redis.models.Employee;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandles;
import java.util.List;
import java.util.Map;

import static kp.clients.redis.services.ServicesConstants.CITY_COUNTRY_FUN;
import static kp.clients.redis.services.ServicesConstants.FULL_NAME_FUN;

/**
 * The helper tool for the services.
 */
public class ServicesHelper {
    private static final Logger logger = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    /**
     * Builds the search criteria.
     *
     * @return the search criteria
     */
    static ZooModel<String, float[]> loadZooModel() throws Exception {

        final Criteria<String, float[]> criteria = Criteria.builder()
                .setTypes(String.class, float[].class)
                .optModelUrls("djl://ai.djl.huggingface.pytorch/sentence-transformers/all-MiniLM-L6-v2")
                .optEngine("PyTorch")
                .optTranslatorFactory(new TextEmbeddingTranslatorFactory())
                .optProgress(new ProgressBar())
                .build();
        return criteria.loadModel();
    }

    /**
     * Reports the query results.
     *
     * @param capsuleMap the capsule map
     * @param label      the label
     */
    public static void reportQueryResults(Map<String, List<Capsule>> capsuleMap, String label) {

        final StringBuilder strBld = new StringBuilder();
        capsuleMap.forEach((key, value) -> {
            strBld.append(String.format("%s[%s]%n", label, key));
            value.forEach(capsule -> strBld.append(
                    String.format(
                            "\t %s[%.3f], name[%18s], city[%26s], occupation[%21s]%n",
                            capsule.flag() ? "distance" : "similarity", capsule.score(),
                            FULL_NAME_FUN.apply(capsule.employee()),
                            CITY_COUNTRY_FUN.apply(capsule.employee()),
                            capsule.employee().occupation()))
            );
        });
        logger.info(strBld.toString());
    }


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
