package kp.clients.redis;

import ai.djl.huggingface.translator.TextEmbeddingTranslatorFactory;
import ai.djl.inference.Predictor;
import ai.djl.repository.zoo.Criteria;
import ai.djl.repository.zoo.ZooModel;
import ai.djl.training.util.ProgressBar;
import kp.clients.redis.models.Person;
import kp.utils.Tools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.RedisClient;
import redis.clients.jedis.exceptions.JedisDataException;
import redis.clients.jedis.params.VAddParams;
import redis.clients.jedis.params.VSimParams;
import redis.clients.jedis.search.FTCreateParams;
import redis.clients.jedis.search.IndexDataType;
import redis.clients.jedis.search.Query;
import redis.clients.jedis.search.SearchResult;
import redis.clients.jedis.search.schemafields.SchemaField;
import redis.clients.jedis.search.schemafields.TagField;
import redis.clients.jedis.search.schemafields.TextField;
import redis.clients.jedis.search.schemafields.VectorField;
import redis.clients.jedis.search.schemafields.VectorField.VectorAlgorithm;

import java.lang.invoke.MethodHandles;
import java.util.List;
import java.util.Map;

/**
 * The AI research with Redis database.
 * Uses DJL classes for model loading and inference.
 */
public class RedisResearch {
    private static final Logger logger = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
    private static final RedisClient CLIENT = PoolInitializer.createClient();

    /**
     * Indexes and queries vectors.
     * <p>
     * Uses the HuggingFace model 'all-MiniLM-L6-v2' to generate the vector embeddings
     * to store and index with Redis Search.
     * </p>
     * <p>
     * <a href="https://redis.io/docs/latest/develop/clients/jedis/vecsearch/">
     * Index and query vectors
     * </a>
     * </p>
     *
     * @param selectionFlag the selection flag
     */
    public static void indexAndQueryVectors(boolean selectionFlag) {

        recreateIndex();

        final Criteria<String, float[]> criteria = Criteria.builder().setTypes(String.class, float[].class)
                .optModelUrls("djl://ai.djl.huggingface.pytorch/sentence-transformers/all-MiniLM-L6-v2")
                .optEngine("PyTorch").optTranslatorFactory(new TextEmbeddingTranslatorFactory())
                .optProgress(new ProgressBar()).build();
        try (ZooModel<String, float[]> zooModel = criteria.loadModel();
             Predictor<String, float[]> predictor = zooModel.newPredictor()) {

            addDocument(predictor, "doc:1", "persons", "That is a very happy person");
            addDocument(predictor, "doc:2", "pets", "That is a happy dog");
            addDocument(predictor, "doc:3", "weather", "Today is a sunny day");

            final String sentence = selectionFlag ? "That is a happy person" : "That is a happy day";
            final SearchResult searchResult = searchNearestNeighborsSortByDistance(sentence, predictor);
            logger.info("""
                    Queried sentence[{}]
                    Results ordered ascending by the vectorDistance:""", sentence);
            searchResult.getDocuments().forEach(document ->
                    logger.info("\t id[{}], vectorDistance[{}], content[{}]",
                            document.getId(), document.get("vectorDistance"), document.get("content")));
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
        }
        logger.info("indexAndQueryVectors():");
    }

    /**
     * Create a vector search index for hash documents
     * with HNSW algorithm and L2 vectorDistance metric.
     * <p>
     * Text embeddings are AI-generated vector representations of the semantic information.
     * </p>
     */
    private static void recreateIndex() {

        try {
            CLIENT.ftDropIndex("vector_idx");
        } catch (JedisDataException e) {
            // an exception is thrown if the index doesn't already exist
        }
        final SchemaField[] schema = {
                TextField.of("content"),
                TagField.of("genre"),
                VectorField.builder()
                        .fieldName("embedding")
                        .algorithm(VectorAlgorithm.HNSW)
                        .attributes(Map.of(
                                "TYPE", "FLOAT32",
                                "DIM", 384,
                                "DISTANCE_METRIC", "L2"
                        ))
                        .build()
        };
        CLIENT.ftCreate("vector_idx",
                FTCreateParams.createParams().addPrefix("doc:").on(IndexDataType.HASH),
                schema
        );
    }

    /**
     * Store hash document with vector embeddings generated from text content.
     *
     * @param predictor the predictor
     * @param key       the key
     * @param genre     the genre
     * @param sentence  the sentence
     */
    private static void addDocument(Predictor<String, float[]> predictor, String key, String genre, String sentence) {

        byte[] embedding;
        try {
            embedding = Tools.floatsToByteString(predictor.predict(sentence));
        } catch (Exception e) {
            // This just allows the code to compile without errors.
            // In a real-world scenario, you would handle the exception properly.
            embedding = new byte[384 * Float.BYTES];
        }
        CLIENT.hset(key, Map.of("content", sentence, "genre", genre));
        CLIENT.hset(key.getBytes(), "embedding".getBytes(), embedding);

    }

    /**
     * Searches the nearest neighbors and sorts the results by vectorDistance.
     * <p>
     * The query is a K nearest neighbors (KNN) search that sorts
     * the results in order of vector vectorDistance from the query vector.
     * </p><p>
     * The vector vectorDistance between two embeddings indicates how similar they are semantically.
     * </p>
     *
     * @param sentence  the sentence
     * @param predictor the predictor
     * @return the search result
     */
    private static SearchResult searchNearestNeighborsSortByDistance(
            String sentence, Predictor<String, float[]> predictor) {

        byte[] embedding;
        try {
            embedding = Tools.floatsToByteString(predictor.predict(sentence));
        } catch (Exception e) {
            embedding = new byte[384 * Float.BYTES];
        }
        int K = 3;
        final Query query = new Query("*=>[KNN $K @embedding $BLOB AS vectorDistance]")
                .returnFields("content", "vectorDistance")
                .addParam("K", K)
                .addParam("BLOB", embedding)
                .setSortBy("vectorDistance", true)
                .dialect(2);
        return CLIENT.ftSearch("vector_idx", query);
    }

    /**
     * Index and query embeddings with Redis vector sets.
     */
    public static void indexAndQueryEmbeddings() {

        final Criteria<String, float[]> criteria = Criteria.builder().setTypes(String.class, float[].class)
                .optModelUrls("djl://ai.djl.huggingface.pytorch/sentence-transformers/all-MiniLM-L6-v2")
                .optEngine("PyTorch").optTranslatorFactory(new TextEmbeddingTranslatorFactory())
                .optProgress(new ProgressBar()).build();
        try (ZooModel<String, float[]> zooModel = criteria.loadModel();
             Predictor<String, float[]> predictor = zooModel.newPredictor()) {

            addPeople(predictor);
            float[] embedding;
            try {
                embedding = predictor.predict("actors");
            } catch (Exception e) {
                embedding = new float[384];
            }
            final String vectorSetDataKey = "famousPeople";
            List<String> results = CLIENT.vsim(vectorSetDataKey, embedding);
            logger.info("actors results:\n\t{}", results);
            final VSimParams limitParams = new VSimParams().count(2);
            results = CLIENT.vsim(vectorSetDataKey, embedding, limitParams);
            logger.info("actors limited results:\n\t{}", results);
            try {
                embedding = predictor.predict("entertainers");
            } catch (Exception e) {
                embedding = new float[384];
            }
            results = CLIENT.vsim(vectorSetDataKey, embedding);
            logger.info("entertainers results:\n\t{}", results);
            try {
                embedding = predictor.predict("science");
            } catch (Exception e) {
                embedding = new float[384];
            }
            final VSimParams filterParams = new VSimParams().filter(".died < 2000");
            results = CLIENT.vsim(vectorSetDataKey, embedding, filterParams);
            logger.info("science 'died before 2000' results:\n\t{}", results);
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
            return;
        }
        logger.info("vectorSetEmbeddings():");
    }

    /**
     * Adds people.
     *
     * @param predictor the predictor
     */
    private static void addPeople(Predictor<String, float[]> predictor) {

        for (Person person : Person.createPeople()) {
            float[] embedding;
            try {
                embedding = predictor.predict(person.description());
            } catch (Exception e) {
                // This just allows the code to compile without errors.
                // In a real-world scenario, you would handle the exception properly.
                embedding = new float[384];
            }
            final String attributes = String.format("{\"born\": %d, \"died\": %d}", person.born(), person.died());
            CLIENT.vadd("famousPeople", embedding, person.name(), new VAddParams().setAttr(attributes));
        }
    }

}
