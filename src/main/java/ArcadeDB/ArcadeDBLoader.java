package ArcadeDB;

import java.io.BufferedReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ArcadeDBLoader {

    private static final String BASE_URL =
            "http://localhost:2480/api/v1";

    private static final String DATABASE =
            "pokec";

    private static final String USER =
            "root";

    private static final String PASSWORD =
            "benchmark";

    private static final int BATCH_SIZE = 1000;

    private static final HttpClient CLIENT =
            HttpClient.newHttpClient();

    public static void main(String[] args) throws Exception {

        Path usersFile = Paths.get(
                "data/benchmark/pokec-150k-users.csv"
        );

        Path relationshipsFile = Paths.get(
                "data/benchmark/pokec-150k-relationships.csv"
        );

        System.out.println("Connecting to ArcadeDB...");

        // -----------------------------------------
        // 1. Prepare schema
        // -----------------------------------------

        prepareSchema();

        System.out.println("ArcadeDB schema ready.");

        // -----------------------------------------
        // 2. Load users
        // -----------------------------------------

        long start = System.nanoTime();

        int usersLoaded =
                loadUsers(usersFile);

        long afterUsers = System.nanoTime();

        // -----------------------------------------
        // 3. Load relationships
        // -----------------------------------------

        int relationshipsLoaded =
                loadRelationships(relationshipsFile);

        long end = System.nanoTime();

        double userTime =
                (afterUsers - start)
                        / 1_000_000_000.0;

        double relationshipTime =
                (end - afterUsers)
                        / 1_000_000_000.0;

        double totalTime =
                (end - start)
                        / 1_000_000_000.0;

        // -----------------------------------------
        // 4. Results
        // -----------------------------------------

        System.out.println();
        System.out.println(
                "========== LOADING COMPLETE =========="
        );

        System.out.println(
                "Users loaded: " + usersLoaded
        );

        System.out.println(
                "Relationships loaded: "
                        + relationshipsLoaded
        );

        System.out.printf(
                "User loading time: %.3f seconds%n",
                userTime
        );

        System.out.printf(
                "Relationship loading time: %.3f seconds%n",
                relationshipTime
        );

        System.out.printf(
                "Total loading time: %.3f seconds%n",
                totalTime
        );

        // -----------------------------------------
        // 5. Verify
        // -----------------------------------------

        verifyDatabase();
    }

    // =====================================================
    // SCHEMA
    // =====================================================

    private static void prepareSchema()
            throws Exception {

        command(
                "sql",
                "CREATE VERTEX TYPE User"
        );

        command(
                "sql",
                "CREATE EDGE TYPE FRIEND"
        );

        command(
                "sql",
                "CREATE PROPERTY User.user_id LONG"
        );

        command(
                "sql",
                "CREATE PROPERTY User.gender INTEGER"
        );

        command(
                "sql",
                "CREATE PROPERTY User.age INTEGER"
        );

        command(
                "sql",
                "CREATE PROPERTY User.region STRING"
        );

        command(
                "sql",
                "CREATE INDEX ON User (user_id) UNIQUE"
        );
    }

    // =====================================================
    // LOAD USERS
    // =====================================================

    private static int loadUsers(
            Path file
    ) throws Exception {

        int totalLoaded = 0;

        try (BufferedReader reader =
                     Files.newBufferedReader(file)) {

            // Skip CSV header
            reader.readLine();

            List<Map<String, Object>> batch =
                    new ArrayList<>(BATCH_SIZE);

            String line;

            while ((line = reader.readLine()) != null) {

                if (line.isBlank()) {
                    continue;
                }

                String[] parts =
                        line.split(",", 4);

                if (parts.length != 4) {
                    throw new RuntimeException(
                            "Invalid user row: " + line
                    );
                }

                Map<String, Object> user =
                        new HashMap<>();

                user.put(
                        "user_id",
                        Long.parseLong(
                                parts[0].trim()
                        )
                );

                user.put(
                        "gender",
                        parseNullableInt(parts[1])
                );

                user.put(
                        "age",
                        parseNullableInt(parts[2])
                );

                user.put(
                        "region",
                        parseNullableString(parts[3])
                );

                batch.add(user);

                if (batch.size() == BATCH_SIZE) {

                    insertUsers(batch);

                    totalLoaded += batch.size();

                    System.out.println(
                            "Users loaded: "
                                    + totalLoaded
                    );

                    batch.clear();
                }
            }

            // Last batch
            if (!batch.isEmpty()) {

                insertUsers(batch);

                totalLoaded += batch.size();

                System.out.println(
                        "Users loaded: "
                                + totalLoaded
                );
            }
        }

        return totalLoaded;
    }

    private static void insertUsers(
            List<Map<String, Object>> users
    ) throws Exception {

        String cypher =
                """
                UNWIND $users AS user
                CREATE (:User {
                    user_id: user.user_id,
                    gender: user.gender,
                    age: user.age,
                    region: user.region
                })
                """;

        commandWithParams(
                "opencypher",
                cypher,
                Map.of("users", users)
        );
    }

    // =====================================================
    // LOAD RELATIONSHIPS
    // =====================================================

    private static int loadRelationships(
            Path file
    ) throws Exception {

        int totalLoaded = 0;

        try (BufferedReader reader =
                     Files.newBufferedReader(file)) {

            // Skip header
            reader.readLine();

            List<Map<String, Object>> batch =
                    new ArrayList<>(BATCH_SIZE);

            String line;

            while ((line = reader.readLine()) != null) {

                if (line.isBlank()) {
                    continue;
                }

                String[] parts =
                        line.split(",");

                if (parts.length != 2) {
                    throw new RuntimeException(
                            "Invalid relationship row: "
                                    + line
                    );
                }

                Map<String, Object> relationship =
                        new HashMap<>();

                relationship.put(
                        "source",
                        Long.parseLong(
                                parts[0].trim()
                        )
                );

                relationship.put(
                        "target",
                        Long.parseLong(
                                parts[1].trim()
                        )
                );

                batch.add(relationship);

                if (batch.size() == BATCH_SIZE) {

                    insertRelationships(batch);

                    totalLoaded += batch.size();

                    System.out.println(
                            "Relationships loaded: "
                                    + totalLoaded
                    );

                    batch.clear();
                }
            }

            // Last batch
            if (!batch.isEmpty()) {

                insertRelationships(batch);

                totalLoaded += batch.size();

                System.out.println(
                        "Relationships loaded: "
                                + totalLoaded
                );
            }
        }

        return totalLoaded;
    }

    private static void insertRelationships(
            List<Map<String, Object>> relationships
    ) throws Exception {

        String cypher =
                """
                UNWIND $relationships AS rel

                MATCH (a:User {
                    user_id: rel.source
                })

                MATCH (b:User {
                    user_id: rel.target
                })

                CREATE (a)-[:FRIEND]->(b)
                """;

        commandWithParams(
                "opencypher",
                cypher,
                Map.of(
                        "relationships",
                        relationships
                )
        );
    }

    // =====================================================
    // VERIFY
    // =====================================================

    private static void verifyDatabase()
            throws Exception {

        String usersQuery =
                """
                MATCH (u:User)
                RETURN count(u) AS count
                """;

        String relationshipsQuery =
                """
                MATCH ()-[r:FRIEND]->()
                RETURN count(r) AS count
                """;

        String usersResponse =
                query(
                        "opencypher",
                        usersQuery
                );

        String relationshipsResponse =
                query(
                        "opencypher",
                        relationshipsQuery
                );

        System.out.println();
        System.out.println(
                "========== VERIFICATION =========="
        );

        System.out.println(
                "Users response:"
        );

        System.out.println(usersResponse);

        System.out.println(
                "Relationships response:"
        );

        System.out.println(relationshipsResponse);
    }

    // =====================================================
    // HTTP COMMAND
    // =====================================================

    private static void command(
            String language,
            String command
    ) throws Exception {

        String body =
                "{"
                        + "\"language\":\""
                        + escapeJson(language)
                        + "\","
                        + "\"command\":\""
                        + escapeJson(command)
                        + "\""
                        + "}";

        sendPost(
                "/command/" + DATABASE,
                body
        );
    }

    private static void commandWithParams(
            String language,
            String command,
            Map<String, Object> params
    ) throws Exception {

        String body =
                "{"
                        + "\"language\":\""
                        + escapeJson(language)
                        + "\","
                        + "\"command\":\""
                        + escapeJson(command)
                        + "\","
                        + "\"params\":"
                        + toJson(params)
                        + "}";

        sendPost(
                "/command/" + DATABASE,
                body
        );
    }

    // =====================================================
    // QUERY
    // =====================================================

    private static String query(
            String language,
            String command
    ) throws Exception {

        String body =
                "{"
                        + "\"language\":\""
                        + escapeJson(language)
                        + "\","
                        + "\"command\":\""
                        + escapeJson(command)
                        + "\""
                        + "}";

        return sendPost(
                "/query/" + DATABASE,
                body
        );
    }

    // =====================================================
    // HTTP
    // =====================================================

    private static String sendPost(
            String endpoint,
            String body
    ) throws Exception {

        String credentials =
                USER + ":" + PASSWORD;

        String encodedCredentials =
                java.util.Base64
                        .getEncoder()
                        .encodeToString(
                                credentials.getBytes()
                        );

        HttpRequest request =
                HttpRequest.newBuilder()
                        .uri(
                                URI.create(
                                        BASE_URL
                                                + endpoint
                                )
                        )
                        .header(
                                "Authorization",
                                "Basic "
                                        + encodedCredentials
                        )
                        .header(
                                "Content-Type",
                                "application/json"
                        )
                        .POST(
                                HttpRequest
                                        .BodyPublishers
                                        .ofString(body)
                        )
                        .build();

        HttpResponse<String> response =
                CLIENT.send(
                        request,
                        HttpResponse.BodyHandlers
                                .ofString()
                );

        if (response.statusCode() < 200 ||
                response.statusCode() >= 300) {

            throw new RuntimeException(
                    "ArcadeDB HTTP "
                            + response.statusCode()
                            + ": "
                            + response.body()
            );
        }

        return response.body();
    }

    // =====================================================
    // JSON SERIALIZER
    // =====================================================

    private static String toJson(
            Object value
    ) {

        if (value == null) {
            return "null";
        }

        if (value instanceof String) {
            return "\""
                    + escapeJson(
                    (String) value
            )
                    + "\"";
        }

        if (value instanceof Number ||
                value instanceof Boolean) {

            return value.toString();
        }

        if (value instanceof Map<?, ?> map) {

            StringBuilder json =
                    new StringBuilder("{");

            boolean first = true;

            for (Map.Entry<?, ?> entry :
                    map.entrySet()) {

                if (!first) {
                    json.append(",");
                }

                first = false;

                json.append("\"")
                        .append(
                                escapeJson(
                                        String.valueOf(
                                                entry.getKey()
                                        )
                                )
                        )
                        .append("\":")
                        .append(
                                toJson(
                                        entry.getValue()
                                )
                        );
            }

            json.append("}");

            return json.toString();
        }

        if (value instanceof List<?> list) {

            StringBuilder json =
                    new StringBuilder("[");

            boolean first = true;

            for (Object item : list) {

                if (!first) {
                    json.append(",");
                }

                first = false;

                json.append(
                        toJson(item)
                );
            }

            json.append("]");

            return json.toString();
        }

        throw new IllegalArgumentException(
                "Unsupported JSON value: "
                        + value.getClass()
        );
    }

    private static String escapeJson(
            String value
    ) {

        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t");
    }

    // =====================================================
    // HELPERS
    // =====================================================

    private static Integer parseNullableInt(
            String value
    ) {

        value = value.trim();

        if (value.equals("null") ||
                value.isEmpty()) {

            return null;
        }

        return Integer.parseInt(value);
    }

    private static String parseNullableString(
            String value
    ) {

        value = value.trim();

        if (value.equals("null") ||
                value.isEmpty()) {

            return null;
        }

        if (value.startsWith("\"") &&
                value.endsWith("\"")) {

            value = value.substring(
                    1,
                    value.length() - 1
            );
        }

        return value.replace(
                "\"\"",
                "\""
        );
    }
}