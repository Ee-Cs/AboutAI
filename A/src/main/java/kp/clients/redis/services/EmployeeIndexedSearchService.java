package kp.clients.redis.services;

import ai.djl.inference.Predictor;
import ai.djl.repository.zoo.ZooModel;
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
import redis.clients.jedis.search.schemafields.SchemaField;
import redis.clients.jedis.search.schemafields.TagField;
import redis.clients.jedis.search.schemafields.TextField;
import redis.clients.jedis.search.schemafields.VectorField;

import java.lang.invoke.MethodHandles;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static kp.clients.redis.services.ServicesConstants.*;

/**
 * Employee service demonstrating KNN queries with vector distance scores.
 * Search One relies on a managed global index registry schema.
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
        try (ZooModel<String, float[]> zooModel = ServicesHelper.createSearchCriteria().loadModel();
             Predictor<String, float[]> predictor = zooModel.newPredictor()) {

            populateEmployees(predictor, Employee::occupation, "occupationEmbedding");
            OCCUPATIONAL_GROUP_LIST.forEach(occupationGroup -> {
                final Query query = createOccupationQuery(predictor, occupationGroup);
                final SearchResult searchResult = CLIENT.ftSearch(EMPLOYEES_INDEX, query);
                capsuleMap.put(occupationGroup, searchResult.getDocuments().stream()
                        .map(DOCUMENT_TO_CAPSULE).toList());
            });
            reportQueryResults(capsuleMap, "occupation group");
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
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
        try (ZooModel<String, float[]> zooModel = ServicesHelper.createSearchCriteria().loadModel();
             Predictor<String, float[]> predictor = zooModel.newPredictor()) {

            populateEmployees(predictor, ServicesConstants.CITY_COUNTRY_FUN, "locationEmbedding");
            CITY_AND_COUNTRY_LIST.forEach(cityAndCountry -> {
                final Query query = createLocationQuery(predictor, cityAndCountry);
                final SearchResult searchResult = CLIENT.ftSearch(EMPLOYEES_INDEX, query);
                capsuleMap.put(cityAndCountry, searchResult.getDocuments().stream()
                        .map(DOCUMENT_TO_CAPSULE).toList());
            });
            reportQueryResults(capsuleMap, "city and country");
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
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
        final SchemaField[] schema = {
                TextField.of("firstName"),
                TextField.of("lastName"),
                TextField.of("occupation"),
                TagField.of("country"),
                TagField.of("city"),
                VectorField.builder()
                        .fieldName("occupationEmbedding")
                        .algorithm(VectorField.VectorAlgorithm.HNSW)
                        .attributes(Map.of(
                                "TYPE", "FLOAT32", "DIM", 384, "DISTANCE_METRIC", "L2"))
                        .build(),
                VectorField.builder()
                        .fieldName("locationEmbedding")
                        .algorithm(VectorField.VectorAlgorithm.HNSW)
                        .attributes(Map.of(
                                "TYPE", "FLOAT32", "DIM", 384, "DISTANCE_METRIC", "L2"))
                        .build()
        };
        CLIENT.ftCreate(EMPLOYEES_INDEX,
                FTCreateParams.createParams().addPrefix(KEY_PREFIX).on(IndexDataType.HASH),
                schema
        );
    }

    /**
     * Populates employees from dataset into native Redis Hashes.
     *
     * @param predictor     the predictor
     * @param inputFunction the input function
     * @param embeddingName the embedding name
     */
    private static void populateEmployees(Predictor<String, float[]> predictor,
                                          Function<Employee, String> inputFunction,
                                          String embeddingName) {

        ServicesHelper.createEmployeesDataset().forEach(employee -> {
            final String key = KEY_PREFIX + ServicesConstants.FULL_NAME_FUN.apply(employee);
            byte[] embedding;
            try {
                embedding = Tools.floatsToByteString(predictor.predict(
                        inputFunction.apply(employee)));
            } catch (Exception e) {
                embedding = new byte[384 * Float.BYTES];
            }
            CLIENT.hset(key, EMPLOYEE_HASH_FUN.apply(employee));
            // Store raw binary vector embedding field
            CLIENT.hset(key.getBytes(), embeddingName.getBytes(), embedding);
        });
    }

    /**
     * Creates the occupation query.
     *
     * @param predictor       the predictor
     * @param occupationGroup the occupation group
     * @return the query
     */
    private static Query createOccupationQuery(Predictor<String, float[]> predictor, String occupationGroup) {

        byte[] embedding;
        try {
            embedding = Tools.floatsToByteString(predictor.predict(occupationGroup));
        } catch (Exception e) {
            embedding = new byte[384 * Float.BYTES];
        }
        return new Query("*=>[KNN $K @occupationEmbedding $BLOB AS vectorDistance]")
                .addParam("K", NUMBER_OF_NEAREST_NEIGHBORS)
                .addParam("BLOB", embedding)
                .setSortBy("vectorDistance", true)
                .dialect(2);
    }

    /**
     * Creates the location query.
     *
     * @param predictor      the predictor
     * @param cityAndCountry the city and country
     * @return the query
     */
    private static Query createLocationQuery(Predictor<String, float[]> predictor, String cityAndCountry) {

        byte[] embedding;
        try {
            embedding = Tools.floatsToByteString(predictor.predict(cityAndCountry));
        } catch (Exception e) {
            embedding = new byte[384 * Float.BYTES];
        }
        return new Query("*=>[KNN $K @locationEmbedding $BLOB AS vectorDistance]")
                .addParam("K", NUMBER_OF_NEAREST_NEIGHBORS)
                .addParam("BLOB", embedding)
                .setSortBy("vectorDistance", true)
                .dialect(2);
    }

    /**
     * Reports the query results.
     *
     * @param capsuleMap the capsule map
     * @param label      the label
     */
    private static void reportQueryResults(Map<String, List<Capsule>> capsuleMap, String label) {

        final StringBuilder strBld = new StringBuilder();
        capsuleMap.forEach((key, value) -> {
            strBld.append(String.format("%s[%s]%n", label, key));
            value.forEach(capsule -> strBld.append(
                    String.format(
                            "\t vector distance[%.3f], name[%18s], city[%26s], occupation[%21s]%n",
                            capsule.vectorDistance(),
                            FULL_NAME_FUN.apply(capsule.employee()),
                            CITY_COUNTRY_FUN.apply(capsule.employee()),
                            capsule.employee().occupation()))
            );
        });
        logger.info(strBld.toString());
    }
}