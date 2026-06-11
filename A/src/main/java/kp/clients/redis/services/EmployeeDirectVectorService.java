package kp.clients.redis.services;

import ai.djl.inference.Predictor;
import ai.djl.repository.zoo.ZooModel;
import kp.clients.redis.PoolInitializer;
import kp.clients.redis.models.Employee;
import org.json.JSONArray;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.Pipeline;
import redis.clients.jedis.RedisClient;
import redis.clients.jedis.Response;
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
                final List<Employee> employees =
                        resolveEmployeesFromVectorSet(EMPLOYEES_OCCUPATION_VECTOR_SET_KEY, embedding);
                employeeMap.put(occupationalGroup, employees);
                logger.info("occupational group[{}], employees count[{}]", occupationalGroup, employees.size());
            });
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
        reportQueryResults(employeeMap, "occupation group");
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
                final List<Employee> employees =
                        resolveEmployeesFromVectorSet(EMPLOYEES_LOCATION_VECTOR_SET_KEY, embedding);
                employeeMap.put(cityAndCountry, employees);
            });
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
        reportQueryResults(employeeMap, "city and country");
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
     * @return the aggregated employee map
     */
    public static Map<String, Map<String, List<Employee>>> aggregateEmployeesByGender() {

        final Set<String> countrySet = ServicesHelper.createEmployeesDataset().stream()
                .map(Employee::country).collect(Collectors.toSet());
        // initialise map
        final Map<String, Map<String, List<Employee>>> aggregatedEmployeeMap = Stream.of(MALE_LABEL, FEMALE_LABEL)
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
                aggregatedEmployeeMap.get(maleScore > femaleScore ? MALE_LABEL : FEMALE_LABEL)
                        .get(employee.country()).add(employee);
            }
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
        aggregatedEmployeeMap.forEach((gender, countryMap) -> {
            logger.info("gender[{}], countries:", gender);
            countryMap.forEach((country, employees) ->
                    logger.info("  country[{}], employees count[{}]", country, employees.size()));
        });
        logger.info("aggregateEmployeesByGender():");
        return aggregatedEmployeeMap;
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
     * Resolves Employee objects directly from Redis Vector Set attributes.
     * <p>
     * Uses vsim to find similar elements, then vgetattr to retrieve the stored JSON attribute payload per element.
     * </p>
     *
     * @param vectorSetKey the Redis vector set key
     * @param embedding    the query embedding
     * @return the resolved employee list
     */
    private static List<Employee> resolveEmployeesFromVectorSet(
            String vectorSetKey, float[] embedding) {

        final List<String> names = CLIENT.vsim(vectorSetKey, embedding, new VSimParams().count(RESULTS_LIMIT));
        final List<Response<String>> responses;
        try (Pipeline pipeline = CLIENT.pipelined()) {
            responses = names.stream().map(name -> pipeline.vgetattr(vectorSetKey, name)).toList();
            pipeline.sync();
        }
        return responses.stream()
                .map(Response::get)
                .map(attr -> Optional.ofNullable(attr)
                        .map(JSON_MAPPER::readTree)
                        .map(NODE_TO_EMPLOYEE)
                        .orElse(null))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * Reports the query results.
     *
     * @param employeeMap the employee map
     * @param label       the label
     */
    private static void reportQueryResults(Map<String, List<Employee>> employeeMap, String label) {

        final StringBuilder strBld = new StringBuilder();
        employeeMap.forEach((key, value) -> {
            strBld.append(String.format("%s[%s]%n", label, key));
            value.forEach(employee -> strBld.append(
                    String.format("\t name[%18s], city[%26s], occupation[%21s]%n",
                            FULL_NAME_FUN.apply(employee), CITY_COUNTRY_FUN.apply(employee), employee.occupation())));
        });
        logger.info(strBld.toString());
    }

}
