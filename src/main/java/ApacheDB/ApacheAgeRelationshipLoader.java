package ApacheDB;

import java.io.BufferedReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.TimeZone;

public class ApacheAgeRelationshipLoader {

    private static final String URL =
            "jdbc:postgresql://localhost:5455/pokec?options=-c%20TimeZone%3DUTC";

    private static final String USER = "ageuser";
    private static final String PASSWORD = "benchmark";

    private static final String GRAPH_NAME = "pokec_graph";

    private static final int BATCH_SIZE = 1000;

    private static final Path RELATIONSHIPS_FILE =
            Paths.get(
                    "data/benchmark/pokec-150k-relationships.csv"
            );

    public static void main(String[] args) throws Exception {

        TimeZone.setDefault(
                TimeZone.getTimeZone("UTC")
        );

        try (Connection conn =
                     DriverManager.getConnection(
                             URL,
                             USER,
                             PASSWORD)) {

            System.out.println(
                    "Connected to Apache AGE!"
            );

            // ==========================================
            // 1. Load AGE
            // ==========================================

            try (Statement stmt =
                         conn.createStatement()) {

                stmt.execute("LOAD 'age'");

                stmt.execute(
                        "SET search_path = ag_catalog, \"$user\", public"
                );
            }

            System.out.println(
                    "AGE extension loaded!"
            );

            // ==========================================
            // 2. Load existing user -> graphid mapping
            // ==========================================

            System.out.println(
                    "Building user_id -> graphid mapping..."
            );

            Map<Long, String> userMap =
                    loadUserMapping(conn);

            System.out.println(
                    "Users in mapping: "
                            + userMap.size()
            );

            // ==========================================
            // 3. Load relationships
            // ==========================================

            long startTime =
                    System.nanoTime();

            int relationshipsLoaded =
                    loadRelationships(
                            conn,
                            userMap
                    );

            long endTime =
                    System.nanoTime();

            double totalTime =
                    (endTime - startTime)
                            / 1_000_000_000.0;

            // ==========================================
            // 4. Results
            // ==========================================

            System.out.println();

            System.out.println(
                    "========== RELATIONSHIP LOADING COMPLETE =========="
            );

            System.out.println(
                    "Relationships loaded: "
                            + relationshipsLoaded
            );

            System.out.printf(
                    "Relationship loading time: %.3f seconds%n",
                    totalTime
            );

            // ==========================================
            // 5. Verification
            // ==========================================

            verifyRelationships(conn);
        }
    }

    // =========================================================
    // LOAD USER MAPPING
    // =========================================================

    private static Map<Long, String> loadUserMapping(
            Connection conn
    ) throws SQLException {

        Map<Long, String> userMap =
                new HashMap<>(300000);

        String query =
                "SELECT * FROM cypher('" +
                        GRAPH_NAME +
                        "', $$" +
                        "MATCH (u:User) " +
                        "RETURN u.user_id, id(u)" +
                        "$$) AS " +
                        "(user_id agtype, vertex_id agtype)";

        try (Statement stmt =
                     conn.createStatement();

             ResultSet rs =
                     stmt.executeQuery(query)) {

            while (rs.next()) {

                String userIdValue =
                        rs.getString(1);

                String vertexIdValue =
                        rs.getString(2);

                long userId =
                        parseAgtypeLong(
                                userIdValue
                        );

                String graphId =
                        vertexIdValue;

                userMap.put(
                        userId,
                        graphId
                );
            }
        }

        return userMap;
    }

    // =========================================================
    // LOAD RELATIONSHIPS
    // =========================================================

    private static int loadRelationships(
            Connection conn,
            Map<Long, String> userMap
    ) throws Exception {

        int totalLoaded = 0;

        StringBuilder batch =
                new StringBuilder();

        int batchCount = 0;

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

                String sourceGraphId =
                        userMap.get(source);

                String targetGraphId =
                        userMap.get(target);

                if (sourceGraphId == null
                        || targetGraphId == null) {

                    throw new RuntimeException(
                            "User not found: "
                                    + source
                                    + " -> "
                                    + target
                    );
                }

                if (batchCount > 0) {
                    batch.append(",");
                }

                batch.append(
                        "{source: "
                ).append(
                        sourceGraphId
                ).append(
                        ", target: "
                ).append(
                        targetGraphId
                ).append(
                        "}"
                );

                batchCount++;

                if (batchCount == BATCH_SIZE) {

                    insertRelationshipBatch(
                            conn,
                            batch
                    );

                    totalLoaded += batchCount;

                    System.out.println(
                            "Relationships loaded: "
                                    + totalLoaded
                    );

                    batch.setLength(0);
                    batchCount = 0;
                }
            }

            // Last batch
            if (batchCount > 0) {

                insertRelationshipBatch(
                        conn,
                        batch
                );

                totalLoaded += batchCount;

                System.out.println(
                        "Relationships loaded: "
                                + totalLoaded
                );
            }
        }

        return totalLoaded;
    }

    // =========================================================
    // INSERT RELATIONSHIP BATCH
    // =========================================================

    private static void insertRelationshipBatch(
            Connection conn,
            StringBuilder batch
    ) throws SQLException {

        String query =
                "SELECT * FROM cypher('" +
                        GRAPH_NAME +
                        "', $$" +

                        "UNWIND [" +
                        batch +
                        "] AS rel " +

                        "MATCH (a) " +
                        "WHERE id(a) = rel.source " +

                        "MATCH (b) " +
                        "WHERE id(b) = rel.target " +

                        "CREATE (a)-[:FRIEND]->(b) " +

                        "RETURN count(rel)" +

                        "$$) AS (count agtype)";

        try (Statement stmt =
                     conn.createStatement()) {

            stmt.executeQuery(query);
        }
    }

    // =========================================================
    // VERIFY RELATIONSHIPS
    // =========================================================

    private static void verifyRelationships(
            Connection conn
    ) throws SQLException {

        String query =
                "SELECT * FROM cypher('" +
                        GRAPH_NAME +
                        "', $$" +
                        "MATCH ()-[r:FRIEND]->() " +
                        "RETURN count(r)" +
                        "$$) AS (count agtype)";

        System.out.println();

        System.out.println(
                "========== VERIFICATION =========="
        );

        try (Statement stmt =
                     conn.createStatement();

             ResultSet rs =
                     stmt.executeQuery(query)) {

            while (rs.next()) {

                System.out.println(
                        "Relationships response:"
                );

                System.out.println(
                        rs.getString(1)
                );
            }
        }
    }

    // =========================================================
    // PARSE AGTYPE INTEGER
    // =========================================================

    private static long parseAgtypeLong(
            String value
    ) {

        value = value.trim();

        // AGE may return values such as:
        // 78849
        // 78849::integer

        int colon =
                value.indexOf("::");

        if (colon >= 0) {
            value =
                    value.substring(
                            0,
                            colon
                    );
        }

        return Long.parseLong(
                value.trim()
        );
    }
}