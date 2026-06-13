package kp.clients.redis;

import ai.djl.huggingface.translator.TextEmbeddingTranslatorFactory;
import ai.djl.inference.Predictor;
import ai.djl.repository.zoo.Criteria;
import ai.djl.repository.zoo.ZooModel;
import ai.djl.training.util.ProgressBar;
import ai.djl.translate.TranslateException;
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
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * The AI research with Redis database.
 * Uses Deep Java Library classes for model loading and inference.
 */
public class RedisResearch {
    private static final Logger logger = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
    private static final RedisClient CLIENT = PoolInitializer.createClient();

    /**
     * Indexes and queries vectors.
     * <p>
     * Uses the HuggingFace model 'all-MiniLM-L6-v2' to generate the vector embeddings
     * to store and index with Redis Search.<br>
     * <a href="https://redis.io/docs/latest/develop/clients/jedis/vecsearch/">
     * Index and query vectors</a>
     * </p>
     */
    public static void indexAndQueryVectors() {

        for (String sentence : List.of("That is a happy person", "Today is a happy day")) {
            recreateIndex();

            final Criteria<String, float[]> criteria = Criteria.builder().setTypes(String.class, float[].class)
                    .optModelUrls("djl://ai.djl.huggingface.pytorch/sentence-transformers/all-MiniLM-L6-v2")
                    .optEngine("PyTorch").optTranslatorFactory(new TextEmbeddingTranslatorFactory())
                    .optProgress(new ProgressBar()).build();
            final StringBuilder strBld = new StringBuilder();
            try (ZooModel<String, float[]> zooModel = criteria.loadModel();
                 Predictor<String, float[]> predictor = zooModel.newPredictor()) {

                addDocument(predictor, "doc:1", "persons", "That is a very happy person");
                addDocument(predictor, "doc:2", "pets", "That is a happy dog");
                addDocument(predictor, "doc:3", "weather", "Today is a sunny day");

                final SearchResult searchResult = searchNearestNeighborsSortByDistance(sentence, predictor);
                strBld.append(String.format("""
                        Queried sentence[%s]
                        Results ordered ascending by the vectorDistance:%n""", sentence));
                searchResult.getDocuments().forEach(document ->
                        strBld.append(String.format("\t vectorDistance[%.3f], content[%s]%n",
                                Double.valueOf(document.get("vectorDistance").toString()), document.get("content"))));
            } catch (Exception e) {
                logger.error("indexAndQueryVectors(): exception[{}]", e.getMessage());
            }
            logger.info(strBld.toString());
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
     * @throws TranslateException the exception
     */
    private static void addDocument(Predictor<String, float[]> predictor, String key, String genre, String sentence)
            throws TranslateException {

        CLIENT.hset(key, Map.of("content", sentence, "genre", genre));
        CLIENT.hset(key.getBytes(), "embedding".getBytes(), Tools.floatsToByteString(predictor.predict(sentence)));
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
     * @throws TranslateException the exception
     */
    private static SearchResult searchNearestNeighborsSortByDistance(
            String sentence, Predictor<String, float[]> predictor) throws TranslateException {

        int K = 3;
        final Query query = new Query("*=>[KNN $K @embedding $BLOB AS vectorDistance]")
                .returnFields("content", "vectorDistance")
                .addParam("K", K)
                .addParam("BLOB", Tools.floatsToByteString(predictor.predict(sentence)))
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
            float[] embedding = predictor.predict("actors");
            final String vectorSetDataKey = "famousPeople";
            List<String> results = CLIENT.vsim(vectorSetDataKey, embedding);
            logger.info("actors results:\n\t{}", results);

            final VSimParams limitParams = new VSimParams().count(2);
            results = CLIENT.vsim(vectorSetDataKey, embedding, limitParams);
            logger.info("actors limited results:\n\t{}", results);

            embedding = predictor.predict("entertainers");
            results = CLIENT.vsim(vectorSetDataKey, embedding);
            logger.info("entertainers results:\n\t{}", results);

            embedding = predictor.predict("science");
            final VSimParams filterParams = new VSimParams().filter(".died < 2000");
            results = CLIENT.vsim(vectorSetDataKey, embedding, filterParams);
            logger.info("science 'died before 2000' results:\n\t{}", results);
        } catch (Exception e) {
            logger.error("vectorSetEmbeddings(): exception[{}]", e.getMessage());
            return;
        }
        logger.info("vectorSetEmbeddings():");
    }

    /**
     * Adds people.
     *
     * @param predictor the predictor
     * @throws TranslateException the exception
     */
    private static void addPeople(Predictor<String, float[]> predictor) throws TranslateException {

        for (Person person : Person.createPeople()) {
            final float[] embedding = predictor.predict(person.description());
            final String attributes = String.format("{\"born\": %d, \"died\": %d}", person.born(), person.died());
            CLIENT.vadd("famousPeople", embedding, person.name(), new VAddParams().setAttr(attributes));
        }
    }

}

/**
 * The person.
 *
 * @param name        the name
 * @param born        date of birth
 * @param died        date of death
 * @param description the description
 */
record Person(String name, int born, int died, String description) {

    /**
     * Creates the dataset.
     *
     * @return the list of persons
     */
    public static List<Person> createPeople() {
        return Arrays.asList(
                new Person("Marie Curie", 1867, 1934, """
                        Polish-French chemist and physicist.
                        The only person ever to win two Nobel prizes for two different sciences."""),
                new Person("Linus Pauling", 1901, 1994, """
                        American chemist and peace activist.
                        One of only two people to win two Nobel prizes in different fields
                        (chemistry and peace)."""),
                new Person("Freddie Mercury", 1946, 1991, """
                        British musician, best known as the lead singer of the rock band Queen.
                        """),
                new Person("Marie Fredriksson", 1958, 2019, """
                        Swedish multi-instrumentalist,
                        mainly known as the lead singer and keyboardist of the band Roxette."""),
                new Person("Paul Erdos", 1913, 1996, """
                        Hungarian mathematician, known for his eccentric personality
                        almost as much as his contributions to many different fields of mathematics."""),
                new Person("Maryam Mirzakhani", 1977, 2017, """
                        Iranian mathematician.
                        The first woman ever to win the Fields medal for her contributions to mathematics.
                        """),
                new Person("Masako Natsume", 1957, 1985, """
                        Japanese actress. She was very famous in Japan but was primarily known elsewhere
                        in the world for her portrayal of Tripitaka in the TV series Monkey.
                        """),
                new Person("Chaim Topol", 1935, 2023, """
                        Israeli actor and singer, usually credited simply as 'Topol'.
                        He was best known for his many appearances as Tevye in the musical Fiddler on the Roof.
                        """)
        );
    }
}