package kp.clients.redis.services;

import kp.clients.redis.models.Capsule;
import kp.clients.redis.models.Employee;
import redis.clients.jedis.search.Document;
import redis.clients.jedis.search.schemafields.SchemaField;
import redis.clients.jedis.search.schemafields.TagField;
import redis.clients.jedis.search.schemafields.TextField;
import redis.clients.jedis.search.schemafields.VectorField;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Services constants.
 */
public class ServicesConstants {
    static final int RESULTS_LIMIT = 5;
    static final String OCCUPATIONAL_GROUP_LABEL = "occupational group";
    static final String CITY_AND_COUNTRY_LABEL = "city and country";
    static final String FEMALE_LABEL = "Female";
    static final String MALE_LABEL = "Male";
    static final String EMPLOYEES_DATASET_KEY = "Employees";
    static final String EMPLOYEES_OCCUPATION_VECTOR_SET_KEY = "EmployeesOccupation";
    static final String EMPLOYEES_LOCATION_VECTOR_SET_KEY = "EmployeesLocation";
    static final String EMPLOYEES_INDEX = "EmployeesIndex";
    static final String KEY_PREFIX = "emp:";
    static final int NUMBER_OF_NEAREST_NEIGHBORS = 5;
    static final String OCCUPATION_EMBEDDING_NAME = "occupationEmbedding";
    static final String LOCATION_EMBEDDING_NAME = "locationEmbedding";
    static final List<String> OCCUPATIONAL_GROUP_LIST = List.of(
            "scientist", "merchant", "musician", "physician", "lawyer");
    static final List<String> CITY_AND_COUNTRY_LIST = List.of(
            "Oxford, Great Britain", "Bourges, France", "Kassel, Germany",
            "Zaragoza, Spain", "Bologna, Italy");
    static final SchemaField[] EMPLOYEE_SCHEMA_FIELDS = new SchemaField[]{
            TextField.of("firstName"),
            TextField.of("lastName"),
            TextField.of("occupation"),
            TagField.of("country"),
            TagField.of("city"),
            VectorField.builder()
                    .fieldName(OCCUPATION_EMBEDDING_NAME)
                    .algorithm(VectorField.VectorAlgorithm.HNSW)
                    .attributes(Map.of(
                            "TYPE", "FLOAT32", "DIM", 384, "DISTANCE_METRIC", "L2"))
                    .build(),
            VectorField.builder()
                    .fieldName(LOCATION_EMBEDDING_NAME)
                    .algorithm(VectorField.VectorAlgorithm.HNSW)
                    .attributes(Map.of(
                            "TYPE", "FLOAT32", "DIM", 384, "DISTANCE_METRIC", "L2"))
                    .build()
    };
    public static final Function<Employee, String> FULL_NAME_FUN =
            employee -> employee.firstName() + " " + employee.lastName();
    public static final Function<Employee, String> CITY_COUNTRY_FUN =
            employee -> employee.city() + ", " + employee.country();
    static final Function<Employee, String> EMPLOYEE_ATTR_FUN = employee -> String.format("""
                    {"firstName": "%s", "lastName": "%s", "occupation": "%s", "country": "%s", "city": "%s"}""",
            employee.firstName(), employee.lastName(), employee.occupation(), employee.country(), employee.city());
    static final Function<Employee, Map<String, String>> EMPLOYEE_HASH_FUN = employee -> Map.of(
            "firstName", employee.firstName(),
            "lastName", employee.lastName(),
            "occupation", employee.occupation(),
            "country", employee.country(),
            "city", employee.city()
    );
    static final BiFunction<JsonNode, String, String> NODE_TO_STRING = (node, name) ->
            node.has(name) ? node.get(name).asString() : "";
    static final Function<JsonNode, Employee> NODE_TO_EMPLOYEE = node ->
            new Employee(
                    NODE_TO_STRING.apply(node, "firstName"),
                    NODE_TO_STRING.apply(node, "lastName"),
                    NODE_TO_STRING.apply(node, "occupation"),
                    NODE_TO_STRING.apply(node, "country"),
                    NODE_TO_STRING.apply(node, "city"));
    static final BiFunction<Document, String, String> DOCUMENT_TO_STRING = (document, property) ->
            document.hasProperty(property) ? document.getString(property) : "";
    static final Function<Document, Capsule> DOCUMENT_TO_CAPSULE = document -> new Capsule(
            new Employee(
                    DOCUMENT_TO_STRING.apply(document, "firstName"),
                    DOCUMENT_TO_STRING.apply(document, "lastName"),
                    DOCUMENT_TO_STRING.apply(document, "occupation"),
                    DOCUMENT_TO_STRING.apply(document, "country"),
                    DOCUMENT_TO_STRING.apply(document, "city")),
            Double.parseDouble(document.getString("vectorDistance")),
            true);
}
