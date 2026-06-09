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

import static kp.clients.redis.services.ServicesConstants.*;

/**
 * AI Research class demonstrating KNN queries with Distance Scores.
 */
public class Aaa {
    private static final Logger logger = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
    private static final RedisClient CLIENT = PoolInitializer.createClient();
    private static final List<List<String>> INPUT_LIST = List.of(
            List.of("musician", "Oxford, Great Britain"),
            List.of("merchant", "Bourges, France"),
            List.of("scientist", "Kassel, Germany"),
            List.of("lawyer", "Zaragoza, Spain"),
            List.of("physician", "Bologna, Italy")
    );
    private static final Function<String, List<List<String>>> INPUT_FUN = og -> List.of(
            List.of(og, "Oxford, Great Britain"),
            List.of(og, "Bourges, France"),
            List.of(og, "Kassel, Germany"),
            List.of(og, "Zaragoza, Spain"),
            List.of(og, "Bologna, Italy")
    );
    private static final Function<Document, String> CITY_COUNTRY_DOC_FUN =
            doc -> doc.getString("city") + ", " + doc.getString("country");
    private static final Function<Document, String> FULL_NAME_DOC_FUN =
            doc -> doc.getString("firstName") + " " + doc.getString("lastName");

    /**
     * Main execution pipeline
     */
    public static void main() {

        OCCUPATIONAL_GROUP_LIST.forEach(og -> {
            recreateIndex();
            try (ZooModel<String, float[]> zooModel = ServicesHelper.createSearchCriteria().loadModel();
                 Predictor<String, float[]> predictor = zooModel.newPredictor()) {
                populateEmployeeLocations(predictor);
                INPUT_FUN.apply(og).forEach(pair -> {
                    String occupationalGroup = pair.get(0);
                    String cityAndCountry = pair.get(1);

                    logger.info("Searching for occupation [{}] near [{}]", occupationalGroup, cityAndCountry);
                    searchWithDistance(predictor, occupationalGroup, cityAndCountry);
                    logger.info("-".repeat(60));
                });
                logger.info("#".repeat(60));
//            INPUT_LIST.forEach(pair -> {
//            });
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
    public static void searchWithDistance(Predictor<String, float[]> predictor, String occupationalGroup, String cityAndCountry) {

        byte[] embedding;
        try {
            embedding = Tools.floatsToByteString(predictor.predict(cityAndCountry));
        } catch (Exception e) {
            embedding = new byte[384 * Float.BYTES];
        }

        // Hybrid query: Filter by text field '@occupation' first, then perform KNN on the filtered set
        String hybridQueryStr = String.format("@occupation:%s=>[KNN 10 @embedding $BLOB AS vectorDistance]", occupationalGroup);

        final Query query = new Query(hybridQueryStr)
                .addParam("BLOB", embedding)
                .setSortBy("vectorDistance", true)
                .dialect(2);

        final SearchResult searchResult = CLIENT.ftSearch(EMPLOYEES_INDEX, query);
        searchResult.getDocuments().forEach(doc -> {
            final double distance = Double.parseDouble(doc.getString("vectorDistance"));
            logger.info("vectorDistance[{}], name[{}], city & country[{}], occupation[{}]",
                    String.format("%.3f", distance),
                    FULL_NAME_DOC_FUN.apply(doc),
                    CITY_COUNTRY_DOC_FUN.apply(doc),
                    doc.getString("occupation"));
        });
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