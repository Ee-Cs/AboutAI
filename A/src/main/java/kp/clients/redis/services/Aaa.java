package kp.clients.redis.services;

import ai.djl.inference.Predictor;
import ai.djl.repository.zoo.ZooModel;
import kp.clients.redis.PoolInitializer;
import kp.utils.Tools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.RedisClient;
import redis.clients.jedis.exceptions.JedisDataException;
import redis.clients.jedis.search.*;
import redis.clients.jedis.search.schemafields.SchemaField;
import redis.clients.jedis.search.schemafields.TagField;
import redis.clients.jedis.search.schemafields.TextField;
import redis.clients.jedis.search.schemafields.VectorField;

import java.lang.invoke.MethodHandles;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static kp.clients.redis.services.ServicesConstants.EMPLOYEES_INDEX;
import static kp.clients.redis.services.ServicesConstants.EMPLOYEE_HASH_FUN;

/**
 * AI Research class demonstrating KNN queries with Distance Scores.
 */
public class Aaa {
    private static final Logger logger = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
    private static final RedisClient CLIENT = PoolInitializer.createClient();
    private static final List<String> OCCUPATIONAL_GROUP_LIST_1 = List.of(
            "scientist", "merchant", "musician", "physician", "lawyer");
    private static final Function<String, List<List<String>>> INPUT_FUN = occupationalGroup -> List.of(
            List.of(occupationalGroup, "Oxford, Great Britain"),
            List.of(occupationalGroup, "Bourges, France"),
            List.of(occupationalGroup, "Kassel, Germany"),
            List.of(occupationalGroup, "Zaragoza, Spain"),
            List.of(occupationalGroup, "Bologna, Italy")
    );
    private static final Function<Document, String> CITY_COUNTRY_DOC_FUN =
            doc -> doc.getString("city") + ", " + doc.getString("country");
    private static final Function<Document, String> FULL_NAME_DOC_FUN =
            doc -> doc.getString("firstName") + " " + doc.getString("lastName");

    /**
     * Main
     */
    public static void main() {
        OCCUPATIONAL_GROUP_LIST_1.forEach(og -> {
            recreateIndex();
            try (ZooModel<String, float[]> zooModel = ServicesHelper.createSearchCriteria().loadModel();
                 Predictor<String, float[]> predictor = zooModel.newPredictor()) {
                populateEmployeeLocations(predictor);
                INPUT_FUN.apply(og).forEach(pair ->
                        searchWithDistance(predictor, pair.getFirst(), pair.getLast()));
                logger.info("=".repeat(120));
            } catch (Exception e) {
                logger.error(e.getMessage(), e);
            }
        });
    }

    /**
     * Populates employee datasets into native Redis Hashes.
     *
     * @param predictor the predictor
     */
    private static void populateEmployeeLocations(Predictor<String, float[]> predictor) {

        ServicesHelper.createEmployeesDataset().forEach(employee -> {
            final String key = "emp:" + ServicesConstants.FULL_NAME_FUN.apply(employee);
            byte[] embedding;
            try {
                embedding = Tools.floatsToByteString(predictor.predict(
                        ServicesConstants.CITY_COUNTRY_FUN.apply(employee)));
            } catch (Exception e) {
                embedding = new byte[384 * Float.BYTES];
            }
            CLIENT.hset(key, EMPLOYEE_HASH_FUN.apply(employee));
            // Store raw binary vector embedding field
            CLIENT.hset(key.getBytes(), "embedding".getBytes(), embedding);
        });
    }

    /**
     * Retrieving Vector Distance Scores filtered by occupational group.
     *
     * @param predictor         the predictor
     * @param occupationalGroup the occupational text filter
     * @param cityAndCountry    the city and country vector target
     */
    public static void searchWithDistance(Predictor<String, float[]> predictor,
                                          String occupationalGroup, String cityAndCountry) {

        byte[] embedding;
        try {
            embedding = Tools.floatsToByteString(predictor.predict(cityAndCountry));
        } catch (Exception e) {
            embedding = new byte[384 * Float.BYTES];
        }
        // Hybrid query: Filter by text field '@occupation' first, then perform KNN on the filtered set
        String primaryFilterQuery = String.format("@occupation:%s", occupationalGroup);
        String hybridQueryStr = String.format("%s=>[KNN 10 @embedding $BLOB AS vectorDistance]", primaryFilterQuery);
        final Query query = new Query(hybridQueryStr)
                .addParam("BLOB", embedding)
                .setSortBy("vectorDistance", true)
                .dialect(2);
        final SearchResult searchResult = CLIENT.ftSearch(EMPLOYEES_INDEX, query);
        final StringBuilder strBld = new StringBuilder();
        strBld.append(String.format("city and country[%26s], occupation group[%21s]%n", cityAndCountry, occupationalGroup));
        searchResult.getDocuments().forEach(doc -> {
            final double distance = Double.parseDouble(doc.getString("vectorDistance"));
            strBld.append(String.format("\t distance[%.3f], name[%18s], city[%26s], occupation[%21s]",
                    distance, FULL_NAME_DOC_FUN.apply(doc),
                    CITY_COUNTRY_DOC_FUN.apply(doc), doc.getString("occupation")));
        });
        if (searchResult.getDocuments().isEmpty()) {
            strBld.append("\t no matches found");
        }
        logger.info(strBld.toString());
    }

    /**
     * Create a vector search index specifically configured for Employee Hashes
     */
    private static void recreateIndex() {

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
                        .fieldName("embedding")
                        .algorithm(VectorField.VectorAlgorithm.HNSW)
                        .attributes(Map.of(
                                "TYPE", "FLOAT32",
                                "DIM", 384,
                                "DISTANCE_METRIC", "L2"
                        ))
                        .build()
        };
        CLIENT.ftCreate(EMPLOYEES_INDEX,
                FTCreateParams.createParams().addPrefix("emp:").on(IndexDataType.HASH),
                schema
        );
    }
}