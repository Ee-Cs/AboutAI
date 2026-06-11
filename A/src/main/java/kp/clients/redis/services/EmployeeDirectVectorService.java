package kp.clients.redis.services;

import ai.djl.inference.Predictor;
import ai.djl.repository.zoo.ZooModel;
import kp.clients.redis.PoolInitializer;
import kp.clients.redis.models.Employee;
import org.json.JSONArray;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.RedisClient;
import redis.clients.jedis.json.Path2;
import redis.clients.jedis.params.VAddParams;
import redis.clients.jedis.params.VSimParams;
import tools.jackson.databind.json.JsonMapper;

import java.lang.invoke.MethodHandles;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static kp.clients.redis.services.ServicesConstants.*;

/**
 * Employee service demonstrating the vector set queries.
 * Search acts directly on decoupled vector set structures.
 */
public class EmployeeDirectVectorService {
    private static final Logger logger = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    private static final RedisClient CLIENT = PoolInitializer.createClient();
    private static final JsonMapper JSON_MAPPER = new JsonMapper();

    /**
     * Adds employees dataset.
     */
    public static void addEmployeesDataset() {

        CLIENT.jsonSet(EMPLOYEES_DATASET_KEY, new Path2("$"),
                new JSONArray(ServicesHelper.createEmployeesDataset()));
        logger.info("addEmployeesDataset():");
    }

    /**
     * Executes similarity search for each generic occupational group.
     * <p>
     * Index and query embeddings with Redis vector sets for corporate employees.
     * Demonstrates semantic occupation approximation using DJL and Redis Vector Search.
     * </p>
     *
     * @return the employee map
     */
    public static Map<String, List<Employee>> findEmployeesFromOccupationalGroup() {

        final Map<String, List<Employee>> employeeMap = new LinkedHashMap<>();
        try (ZooModel<String, float[]> zooModel = ServicesHelper.createSearchCriteria().loadModel();
             Predictor<String, float[]> predictor = zooModel.newPredictor()) {

            addEmployeeOccupations(predictor);

            OCCUPATIONAL_GROUP_LIST.forEach(occupationalGroup -> {
                float[] embedding;
                try {
                    embedding = predictor.predict(occupationalGroup);
                } catch (Exception e) {
                    embedding = new float[384];
                }
                final List<String> results = CLIENT.vsim(EMPLOYEES_OCCUPATION_VECTOR_SET_KEY, embedding,
                        new VSimParams().count(RESULTS_LIMIT));
                final List<Employee> employees = results.stream().map(EmployeeDirectVectorService::findEmployeeInDataset)
                        .filter(Objects::nonNull).collect(Collectors.toList());
                employeeMap.put(occupationalGroup, employees);
                logger.info("occupational group[{}], results:\n\t{}", occupationalGroup, results);
            });
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
        logger.info("findEmployeesFromOccupationalGroup():");
        return employeeMap;
    }

    /**
     * Adds employee occupation vectors into a Redis vector set.
     *
     * @param predictor the DJL predictor for generating text embeddings
     */
    private static void addEmployeeOccupations(Predictor<String, float[]> predictor) {

        ServicesHelper.createEmployeesDataset().forEach(employee -> {
            float[] embedding;
            try {
                embedding = predictor.predict(employee.occupation());
            } catch (Exception e) {
                embedding = new float[384];
            }
            CLIENT.vadd(EMPLOYEES_OCCUPATION_VECTOR_SET_KEY, embedding, FULL_NAME_FUN.apply(employee),
                    new VAddParams().setAttr(EMPLOYEE_ATTR_FUN.apply(employee)));
        });
    }

    /**
     * Find employees located near a given city using semantic location embeddings.
     * <p>
     * Demonstrates how text-embedding models approximate regional and national grouping.
     * </p>
     *
     * @return the employee map
     */
    public static Map<String, List<Employee>> findEmployeesNearCity() {

        final Map<String, List<Employee>> employeeMap = new LinkedHashMap<>();
        try (ZooModel<String, float[]> zooModel = ServicesHelper.createSearchCriteria().loadModel();
             Predictor<String, float[]> predictor = zooModel.newPredictor()) {

            addEmployeeLocations(predictor);

            CITY_AND_COUNTRY_LIST.forEach(cityAndCountry -> {
                float[] embedding;
                try {
                    embedding = predictor.predict(cityAndCountry);
                } catch (Exception e) {
                    embedding = new float[384];
                }
                // Query Redis Vector Set for the semantically closest location profiles
                final List<String> results = CLIENT.vsim(
                        EMPLOYEES_LOCATION_VECTOR_SET_KEY, embedding, new VSimParams().count(RESULTS_LIMIT));
                final List<Employee> employees = results.stream().map(EmployeeDirectVectorService::findEmployeeInDataset)
                        .filter(Objects::nonNull).collect(Collectors.toList());
                employeeMap.put(cityAndCountry, employees);
                logger.info("city-and-country[{}], results:\n\t{}", cityAndCountry, results);
            });
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
        logger.info("findEmployeesNearCity():");
        return employeeMap;
    }

    /**
     * Adds employee location vectors into a Redis vector set.
     *
     * @param predictor the DJL predictor for generating text embeddings
     */
    private static void addEmployeeLocations(Predictor<String, float[]> predictor) {

        ServicesHelper.createEmployeesDataset().forEach(employee -> {
            float[] embedding;
            try {
                embedding = predictor.predict(CITY_COUNTRY_FUN.apply(employee));
            } catch (Exception e) {
                embedding = new float[384];
            }
            CLIENT.vadd(EMPLOYEES_LOCATION_VECTOR_SET_KEY, embedding, FULL_NAME_FUN.apply(employee),
                    new VAddParams().setAttr(EMPLOYEE_ATTR_FUN.apply(employee)));
        });
    }

    /**
     * Aggregates employees by gender.
     *
     * @return the employee map
     */
    public static Map<String, Map<String, List<Employee>>> aggregateEmployeesByGender() {

        final Set<String> countrySet = ServicesHelper.createEmployeesDataset().stream()
                .map(Employee::country).collect(Collectors.toSet());
        final Map<String, Map<String, List<Employee>>> employeeMap = Stream.of(MALE_LABEL, FEMALE_LABEL)
                .collect(
                        Collectors.toMap(
                                gender -> gender,
                                _ -> countrySet.stream().collect(
                                        Collectors.toMap(country -> country,
                                                _ -> new ArrayList<>(),
                                                (employees, _) -> employees,
                                                TreeMap::new))
                        ));
        try (ZooModel<String, float[]> zooModel = ServicesHelper.createSearchCriteria().loadModel();
             Predictor<String, float[]> predictor = zooModel.newPredictor()) {

            final float[] maleAnchorVector = predictor.predict("male first name");
            final float[] femaleAnchorVector = predictor.predict("female first name");
            for (Employee employee : ServicesHelper.createEmployeesDataset()) {
                float[] nameEmbedding = predictor.predict(employee.firstName());
                double maleScore = calculateDotProduct(nameEmbedding, maleAnchorVector);
                double femaleScore = calculateDotProduct(nameEmbedding, femaleAnchorVector);
                final Map<String, List<Employee>> countryMap =
                        employeeMap.get(maleScore > femaleScore ? MALE_LABEL : FEMALE_LABEL);
                List<Employee> list = countryMap.get(employee.country());
                list.add(employee);
            }
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
        logger.info("aggregateEmployeesByGender():");
        employeeMap.forEach((gender, countryMap) -> {
            logger.info("gender[{}], countries:", gender);
            countryMap.forEach((country, employees) -> {
                logger.info("  country[{}], employees:", country);
                employees.forEach(employee -> logger.info("    {}", employee));
            });
        });
        return employeeMap;
    }

    /**
     * Calculates similarity (dot product).
     *
     * @param vectorA the A vector
     * @param vectorB the B vector
     * @return the dot product
     */
    private static double calculateDotProduct(float[] vectorA, float[] vectorB) {

        double dot = 0.0;
        for (int i = 0; i < vectorA.length; i++) {
            dot += vectorA[i] * vectorB[i];
        }
        return dot;
    }

    /**
     * Finds employee in dataset.
     *
     * @param fullName the full name
     * @return the employee
     */
    private static Employee findEmployeeInDataset(String fullName) {

        final Optional<Path2> pathOpt = Optional.ofNullable(fullName).map(arg -> arg.split(" "))
                .filter(arr -> !arr[0].isBlank() && !arr[1].isBlank())
                .map(arr -> String.format("$[?(@.firstName=='%s' && @.lastName=='%s')]", arr[0], arr[1]))
                .map(Path2::new);
        if (pathOpt.isEmpty()) {
            return null;
        }
        final Object json = CLIENT.jsonGet(EMPLOYEES_DATASET_KEY, pathOpt.get());
        return Optional.ofNullable(json).map(Object::toString).map(JSON_MAPPER::readTree)
                .map(node -> node.get(0)).map(NODE_TO_EMPLOYEE).orElse(null);
    }

}
