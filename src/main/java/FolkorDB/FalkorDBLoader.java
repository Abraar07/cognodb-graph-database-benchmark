package FolkorDB;

import com.falkordb.Driver;
import com.falkordb.FalkorDB;
import com.falkordb.Graph;

import java.io.BufferedReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class FalkorDBLoader {

    private static final String GRAPH_NAME = "pokec";

    private static final int BATCH_SIZE = 1000;

    private static final Path USERS_FILE =
            Paths.get("data/benchmark/pokec-150k-users.csv");

    private static final Path RELATIONSHIPS_FILE =
            Paths.get("data/benchmark/pokec-150k-relationships.csv");

    public static void main(String[] args) throws Exception {

        Driver driver = FalkorDB.driver(
                "localhost",
                6379
        );

        Graph graph = driver.graph(GRAPH_NAME);

        System.out.println("Connected to FalkorDB!");

        // ==========================================
        // 1. Create index
        // ==========================================

        try {
            graph.query(
                    "CREATE INDEX FOR (u:User) ON (u.user_id)"
            );

            System.out.println("User index created.");
        } catch (Exception e) {
            System.out.println(
                    "Index already exists or could not be recreated."
            );
        }

        // ==========================================
        // 2. Load users
        // ==========================================

        long start = System.nanoTime();

        int usersLoaded =
                loadUsers(graph);

        long afterUsers = System.nanoTime();

        // ==========================================
        // 3. Load relationships
        // ==========================================

        int relationshipsLoaded =
                loadRelationships(graph);

        long end = System.nanoTime();

        double userTime =
                (afterUsers - start) / 1_000_000_000.0;

        double relationshipTime =
                (end - afterUsers) / 1_000_000_000.0;

        double totalTime =
                (end - start) / 1_000_000_000.0;

        // ==========================================
        // 4. Results
        // ==========================================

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

        // ==========================================
        // 5. Verification
        // ==========================================

        verify(graph);
    }

    // =========================================================
    // LOAD USERS
    // =========================================================

    private static int loadUsers(
            Graph graph
    ) throws Exception {

        int totalLoaded = 0;

        List<String> batch =
                new ArrayList<>(BATCH_SIZE);

        try (BufferedReader reader =
                     Files.newBufferedReader(USERS_FILE)) {

            // Skip CSV header
            reader.readLine();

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

                long userId =
                        Long.parseLong(parts[0].trim());

                String gender =
                        nullableInteger(parts[1]);

                String age =
                        nullableInteger(parts[2]);

                String region =
                        nullableString(parts[3]);

                String userMap =
                        "{user_id: " + userId
                                + ", gender: " + gender
                                + ", age: " + age
                                + ", region: " + region
                                + "}";

                batch.add(userMap);

                if (batch.size() == BATCH_SIZE) {

                    insertUsers(graph, batch);

                    totalLoaded += batch.size();

                    System.out.println(
                            "Users loaded: "
                                    + totalLoaded
                    );

                    batch.clear();
                }
            }

            // Remaining records
            if (!batch.isEmpty()) {

                insertUsers(graph, batch);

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
            Graph graph,
            List<String> batch
    ) {

        String query =
                "UNWIND ["
                        + String.join(",", batch)
                        + "] AS user "
                        + "CREATE (:User {"
                        + "user_id: user.user_id, "
                        + "gender: user.gender, "
                        + "age: user.age, "
                        + "region: user.region"
                        + "})";

        graph.query(query);
    }

    // =========================================================
    // LOAD RELATIONSHIPS
    // =========================================================

    private static int loadRelationships(
            Graph graph
    ) throws Exception {

        int totalLoaded = 0;

        List<String> batch =
                new ArrayList<>(BATCH_SIZE);

        try (BufferedReader reader =
                     Files.newBufferedReader(
                             RELATIONSHIPS_FILE
                     )) {

            // Skip CSV header
            reader.readLine();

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

                long source =
                        Long.parseLong(
                                parts[0].trim()
                        );

                long target =
                        Long.parseLong(
                                parts[1].trim()
                        );

                batch.add(
                        "{source: "
                                + source
                                + ", target: "
                                + target
                                + "}"
                );

                if (batch.size() == BATCH_SIZE) {

                    insertRelationships(
                            graph,
                            batch
                    );

                    totalLoaded += batch.size();

                    System.out.println(
                            "Relationships loaded: "
                                    + totalLoaded
                    );

                    batch.clear();
                }
            }

            // Remaining records
            if (!batch.isEmpty()) {

                insertRelationships(
                        graph,
                        batch
                );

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
            Graph graph,
            List<String> batch
    ) {

        String query =
                "UNWIND ["
                        + String.join(",", batch)
                        + "] AS rel "
                        + "MATCH (a:User {"
                        + "user_id: rel.source"
                        + "}) "
                        + "MATCH (b:User {"
                        + "user_id: rel.target"
                        + "}) "
                        + "CREATE (a)-[:FRIEND]->(b)";

        graph.query(query);
    }

    // =========================================================
    // VERIFICATION
    // =========================================================

    private static void verify(
            Graph graph
    ) {

        var users =
                graph.query(
                        "MATCH (u:User) "
                                + "RETURN count(u) AS count"
                );

        var relationships =
                graph.query(
                        "MATCH ()-[r:FRIEND]->() "
                                + "RETURN count(r) AS count"
                );

        System.out.println();
        System.out.println(
                "========== VERIFICATION =========="
        );

        System.out.println(
                "Users response:"
        );

        System.out.println(users);

        System.out.println(
                "Relationships response:"
        );

        System.out.println(relationships);
    }

    // =========================================================
    // HELPERS
    // =========================================================

    private static String nullableInteger(
            String value
    ) {

        value = value.trim();

        if (value.equalsIgnoreCase("null")
                || value.isEmpty()) {

            return "null";
        }

        return value;
    }

    private static String nullableString(
            String value
    ) {

        value = value.trim();

        if (value.equalsIgnoreCase("null")
                || value.isEmpty()) {

            return "null";
        }

        // Remove surrounding CSV quotes
        if (value.startsWith("\"")
                && value.endsWith("\"")) {

            value = value.substring(
                    1,
                    value.length() - 1
            );
        }

        // Escape Cypher single quotes
        value = value.replace(
                "'",
                "\\'"
        );

        return "'" + value + "'";
    }
}