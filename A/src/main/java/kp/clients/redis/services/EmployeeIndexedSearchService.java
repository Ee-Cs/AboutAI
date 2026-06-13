package kp.clients.redis.services;

import ai.djl.inference.Predictor;
import ai.djl.repository.zoo.ZooModel;
import ai.djl.translate.TranslateException;
import kp.clients.redis.PoolInitializer;
import kp.clients.redis.models.Capsule;
import kp.clients.redis.models.Employee;
import kp.utils.Tools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.RedisClient;
import redis.clients.jedis.exceptions.JedisDataException;
import redis.clients.jedis.search.FTCreateParams;
import redis.clients.jedis.search.IndexDataType;
import redis.clients.jedis.search.Query;
import redis.clients.jedis.search.SearchResult;

import java.lang.invoke.MethodHandles;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static kp.clients.redis.services.ServicesConstants.*;

/**
 * Employee service demonstrating KNN queries with vector distance scores.
 */
public class EmployeeIndexedSearchService {
    private static final Logger logger = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
    private static final RedisClient CLIENT = PoolInitializer.createClient();

    /**
     * Executes similarity search for each generic occupational group.
     *
     * @return the capsule map
     */
    public static Map<String, List<Capsule>> findEmployeesFromOccupationalGroup() {

        recreateVectorSearchIndex();
        final Map<String, List<Capsule>> capsuleMap = new LinkedHashMap<>();
        try (ZooModel<String, float[]> zooModel = ServicesHelper.loadZooModel();
             Predictor<String, float[]> predictor = zooModel.newPredictor()) {

            populateEmployees(predictor, Employee::occupation, OCCUPATION_EMBEDDING_NAME);
            for (String occupationGroup : OCCUPATIONAL_GROUP_LIST) {
                final Query query = createNearestNeighborQuery(predictor, occupationGroup, OCCUPATION_EMBEDDING_NAME);
                final SearchResult searchResult = CLIENT.ftSearch(EMPLOYEES_INDEX, query);
                capsuleMap.put(occupationGroup, searchResult.getDocuments().stream()
                        .map(DOCUMENT_TO_CAPSULE).toList());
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
     *
     * @return the capsule map
     */
    public static Map<String, List<Capsule>> findEmployeesNearCity() {

        recreateVectorSearchIndex();
        final Map<String, List<Capsule>> capsuleMap = new LinkedHashMap<>();
        try (ZooModel<String, float[]> zooModel = ServicesHelper.loadZooModel();
             Predictor<String, float[]> predictor = zooModel.newPredictor()) {

            populateEmployees(predictor, ServicesConstants.CITY_COUNTRY_FUN, LOCATION_EMBEDDING_NAME);
            for (String cityAndCountry : CITY_AND_COUNTRY_LIST) {
                final Query query = createNearestNeighborQuery(predictor, cityAndCountry, LOCATION_EMBEDDING_NAME);
                final SearchResult searchResult = CLIENT.ftSearch(EMPLOYEES_INDEX, query);
                capsuleMap.put(cityAndCountry, searchResult.getDocuments().stream()
                        .map(DOCUMENT_TO_CAPSULE).toList());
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
     * Create a vector search index specifically configured for Employee Hashes
     */
    private static void recreateVectorSearchIndex() {

        try {
            CLIENT.ftDropIndex(EMPLOYEES_INDEX);
        } catch (JedisDataException e) {
            // An exception is safely caught if the index doesn't already exist
        }
        CLIENT.ftCreate(EMPLOYEES_INDEX,
                FTCreateParams.createParams().addPrefix(KEY_PREFIX).on(IndexDataType.HASH), EMPLOYEE_SCHEMA_FIELDS);
    }

    /**
     * Populates employees from dataset into native Redis Hashes.
     *
     * @param predictor     the predictor
     * @param inputFunction the input function
     * @param embeddingName the embedding name
     * @throws TranslateException the exception
     */
    private static void populateEmployees(Predictor<String, float[]> predictor,
                                          Function<Employee, String> inputFunction,
                                          String embeddingName) throws TranslateException {

        for (Employee employee : ServicesHelper.createEmployeesDataset()) {
            final String key = KEY_PREFIX + ServicesConstants.FULL_NAME_FUN.apply(employee);
            CLIENT.hset(key, EMPLOYEE_HASH_FUN.apply(employee));
            // Store raw binary vector embedding field
            CLIENT.hset(key.getBytes(), embeddingName.getBytes(),
                    Tools.floatsToByteString(predictor.predict(inputFunction.apply(employee))));
        }
    }

    /**
     * Creates the nearest neighbor query.
     *
     * @param predictor the predictor
     * @param input     the predictor input
     * @return the query
     * @throws TranslateException the exception
     */
    private static Query createNearestNeighborQuery(
            Predictor<String, float[]> predictor, String input, String embeddingName) throws TranslateException {

        final String queryString = String.format("*=>[KNN $K @%s $BLOB AS vectorDistance]", embeddingName);
        return new Query(queryString)
                .addParam("K", NUMBER_OF_NEAREST_NEIGHBORS)
                .addParam("BLOB", Tools.floatsToByteString(predictor.predict(input)))
                .setSortBy("vectorDistance", true)
                .dialect(2);
    }
}