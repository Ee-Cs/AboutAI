package kp.clients.redis.services;

import ai.djl.inference.Predictor;
import ai.djl.repository.zoo.ZooModel;
import ai.djl.translate.TranslateException;
import kp.clients.redis.PoolInitializer;
import kp.clients.redis.models.Capsule;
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
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static kp.clients.redis.services.ServicesConstants.*;

/**
 * Employee service demonstrating the vector set queries.
 * <p>
 * Search acts directly on decoupled vector set structures.
 * </p>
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
     * @return the capsule map
     */
    public static Map<String, List<Capsule>> findEmployeesFromOccupationalGroup() {

        final Map<String, List<Capsule>> capsuleMap = new LinkedHashMap<>();
        try (ZooModel<String, float[]> zooModel = ServicesHelper.loadZooModel();
             Predictor<String, float[]> predictor = zooModel.newPredictor()) {

            addEmployeeOccupations(predictor);
            for (String occupationalGroup : OCCUPATIONAL_GROUP_LIST) {
                final float[] embedding = predictor.predict(occupationalGroup);
                capsuleMap.put(occupationalGroup,
                        resolveEmployeesFromVectorSet(EMPLOYEES_OCCUPATION_VECTOR_SET_KEY, embedding));
            }
        } catch (Exception e) {
            logger.error("findEmployeesFromOccupationalGroup(): exception[{}]", e.getMessage());
            return Map.of();
        }
        ServicesHelper.reportQueryResults(capsuleMap, OCCUPATIONAL_GROUP_LABEL);
        logger.info("findEmployeesFromOccupationalGroup():");
        return capsuleMap;
    }

    /**
     * Find employees located near a given city using semantic location embeddings.
     * <p>
     * Demonstrates how text-embedding models approximate regional and national grouping.
     * </p>
     *
     * @return the capsule map
     */
    public static Map<String, List<Capsule>> findEmployeesNearCity() {

        final Map<String, List<Capsule>> capsuleMap = new LinkedHashMap<>();
        try (ZooModel<String, float[]> zooModel = ServicesHelper.loadZooModel();
             Predictor<String, float[]> predictor = zooModel.newPredictor()) {

            addEmployeeLocations(predictor);
            for (String cityAndCountry : CITY_AND_COUNTRY_LIST) {
                final float[] embedding = predictor.predict(cityAndCountry);
                capsuleMap.put(cityAndCountry,
                        resolveEmployeesFromVectorSet(EMPLOYEES_LOCATION_VECTOR_SET_KEY, embedding));
            }
        } catch (Exception e) {
            logger.error("findEmployeesNearCity(): exception[{}]", e.getMessage());
            return Map.of();
        }
        ServicesHelper.reportQueryResults(capsuleMap, CITY_AND_COUNTRY_LABEL);
        logger.info("findEmployeesNearCity():");
        return capsuleMap;
    }

    /**
     * Aggregates employees by gender.
     *
     * @return the aggregated employee map
     */
    public static Map<String, Map<String, List<Employee>>> aggregateEmployeesByGender() {

        final Map<String, Map<String, List<Employee>>> aggregatedEmployeeMap = initializeAggregatedEmployeeMap();
        try (ZooModel<String, float[]> zooModel = ServicesHelper.loadZooModel();
             Predictor<String, float[]> predictor = zooModel.newPredictor()) {

            final float[] maleAnchorVector = predictor.predict("male first name");
            final float[] femaleAnchorVector = predictor.predict("female first name");
            for (Employee employee : ServicesHelper.createEmployeesDataset()) {
                final float[] nameEmbedding = predictor.predict(employee.firstName());
                final double maleScore = calculateDotProduct(nameEmbedding, maleAnchorVector);
                final double femaleScore = calculateDotProduct(nameEmbedding, femaleAnchorVector);
                aggregatedEmployeeMap.get(maleScore > femaleScore ? MALE_LABEL : FEMALE_LABEL)
                        .get(employee.country()).add(employee);
            }
        } catch (Exception e) {
            logger.error("aggregateEmployeesByGender(): exception[{}]", e.getMessage());
            return Map.of();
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
     * Adds employee occupation vectors into a Redis vector set.
     *
     * @param predictor the DJL predictor for generating text embeddings
     * @throws TranslateException the exception
     */
    private static void addEmployeeOccupations(Predictor<String, float[]> predictor) throws TranslateException {

        for (Employee employee : ServicesHelper.createEmployeesDataset()) {
            float[] embedding = predictor.predict(employee.occupation());
            CLIENT.vadd(EMPLOYEES_OCCUPATION_VECTOR_SET_KEY, embedding, FULL_NAME_FUN.apply(employee),
                    new VAddParams().setAttr(EMPLOYEE_ATTR_FUN.apply(employee)));
        }
    }

    /**
     * Adds employee location vectors into a Redis vector set.
     *
     * @param predictor the DJL predictor for generating text embeddings
     * @throws TranslateException the exception
     */
    private static void addEmployeeLocations(Predictor<String, float[]> predictor) throws TranslateException {

        for (Employee employee : ServicesHelper.createEmployeesDataset()) {
            float[] embedding = predictor.predict(CITY_COUNTRY_FUN.apply(employee));
            CLIENT.vadd(EMPLOYEES_LOCATION_VECTOR_SET_KEY, embedding, FULL_NAME_FUN.apply(employee),
                    new VAddParams().setAttr(EMPLOYEE_ATTR_FUN.apply(employee)));
        }
    }

    /**
     * Initialize the aggregated employee map.
     *
     * @return the aggregated employee map
     */
    private static Map<String, Map<String, List<Employee>>> initializeAggregatedEmployeeMap() {

        final Set<String> countrySet = ServicesHelper.createEmployeesDataset().stream()
                .map(Employee::country).collect(Collectors.toSet());
        return Stream.of(MALE_LABEL, FEMALE_LABEL)
                .collect(
                        Collectors.toMap(
                                gender -> gender,
                                _ -> countrySet.stream().collect(
                                        Collectors.toMap(country -> country,
                                                _ -> new ArrayList<>(),
                                                (employees, _) -> employees,
                                                TreeMap::new))
                        )
                );
    }

    /**
     * Calculates similarity (dot product).
     *
     * @param vectorA the A vector
     * @param vectorB the B vector
     * @return the dot product
     */
    private static double calculateDotProduct(float[] vectorA, float[] vectorB) {
        return IntStream.range(0, vectorA.length).mapToDouble(i -> vectorA[i] * vectorB[i]).sum();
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
    private static List<Capsule> resolveEmployeesFromVectorSet(String vectorSetKey, float[] embedding) {

        final Map<String, Double> namesWithScoresMap =
                CLIENT.vsimWithScores(vectorSetKey, embedding, new VSimParams().count(RESULTS_LIMIT));
        final Map<String, Response<String>> responseMap = new LinkedHashMap<>();
        try (Pipeline pipeline = CLIENT.pipelined()) {
            namesWithScoresMap.keySet().forEach(name ->
                    responseMap.put(name, pipeline.vgetattr(vectorSetKey, name)));
            pipeline.sync();
        }
        return responseMap.entrySet().stream().map(entry ->
                Optional.of(entry.getValue())
                        .map(Response::get)
                        .map(JSON_MAPPER::readTree)
                        .map(NODE_TO_EMPLOYEE)
                        .map(emp -> new Capsule(emp, namesWithScoresMap.get(entry.getKey()), false))
        ).filter(Optional::isPresent).map(Optional::get).collect(Collectors.toList());
    }

}
