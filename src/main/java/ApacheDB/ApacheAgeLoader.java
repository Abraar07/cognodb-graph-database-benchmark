package ApacheDB;

import java.io.BufferedReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

public class ApacheAgeLoader {

    private static final String URL =
            "jdbc:postgresql://localhost:5455/pokec?options=-c%20TimeZone%3DUTC";

    private static final String USER = "ageuser";
    private static final String PASSWORD = "benchmark";

    private static final String GRAPH_NAME = "pokec_graph";

    private static final int BATCH_SIZE = 1000;

    private static final Path USERS_FILE =
            Paths.get("data/benchmark/pokec-150k-users.csv");

    private static final Path RELATIONSHIPS_FILE =
            Paths.get("data/benchmark/pokec-150k-relationships.csv");

    public static void main(String[] args) throws Exception {

        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));

        try (Connection conn =
                     DriverManager.getConnection(
                             URL,
                             USER,
                             PASSWORD)) {

            System.out.println("Connected to Apache AGE!");

            // ==========================================
            // 1. Load AGE
            // ==========================================

            try (Statement stmt = conn.createStatement()) {
                stmt.execute("LOAD 'age'");
                stmt.execute(
                        "SET search_path = ag_catalog, \"$user\", public"
                );
            }

            System.out.println("AGE extension loaded!");

            // ==========================================
            // 2. Create benchmark graph
            // ==========================================

            createGraph(conn);

            // ==========================================
            // 3. Load users
            // ==========================================

            long startTime = System.nanoTime();

            int usersLoaded = loadUsers(conn);

            long afterUsers = System.nanoTime();

            // ==========================================
            // 4. Load relationships
            // ==========================================

            int relationshipsLoaded =
                    loadRelationships(conn);

            long endTime = System.nanoTime();

            double userTime =
                    (afterUsers - startTime)
                            / 1_000_000_000.0;

            double relationshipTime =
                    (endTime - afterUsers)
                            / 1_000_000_000.0;

            double totalTime =
                    (endTime - startTime)
                            / 1_000_000_000.0;

            // ==========================================
            // 5. Results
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
            // 6. Verification
            // ==========================================

            verify(conn);
        }
    }

    // =========================================================
    // CREATE GRAPH
    // =========================================================

    private static void createGraph(
            Connection conn
    ) throws SQLException {

        try (Statement stmt = conn.createStatement()) {

            try {

                stmt.execute(
                        "SELECT create_graph('" +
                                GRAPH_NAME +
                                "')"
                );

                System.out.println(
                        "Graph created: " + GRAPH_NAME
                );

            } catch (SQLException e) {

                if (e.getMessage()
                        .toLowerCase()
                        .contains("already exists")) {

                    throw new SQLException(
                            "Graph '" +
                                    GRAPH_NAME +
                                    "' already exists. " +
                                    "Do not run the loader again " +
                                    "unless the graph is cleared.",
                            e
                    );

                } else {
                    throw e;
                }
            }
        }
    }

    // =========================================================
    // LOAD USERS
    // =========================================================

    private static int loadUsers(
            Connection conn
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
                        Long.parseLong(
                                parts[0].trim()
                        );

                String gender =
                        nullableInteger(parts[1]);

                String age =
                        nullableInteger(parts[2]);

                String region =
                        nullableString(parts[3]);

                String userMap =
                        "{user_id: " + userId +
                                ", gender: " + gender +
                                ", age: " + age +
                                ", region: " + region +
                                "}";

                batch.add(userMap);

                if (batch.size() == BATCH_SIZE) {

                    insertUsers(conn, batch);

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

                insertUsers(conn, batch);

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
            Connection conn,
            List<String> batch
    ) throws SQLException {

        String query =
                "SELECT * FROM cypher('" +
                        GRAPH_NAME +
                        "', $$" +

                        "UNWIND [" +
                        String.join(",", batch) +
                        "] AS user " +

                        "CREATE (:User {" +
                        "user_id: user.user_id, " +
                        "gender: user.gender, " +
                        "age: user.age, " +
                        "region: user.region" +
                        "}) " +

                        "RETURN count(user)" +

                        "$$) AS (count agtype)";

        try (Statement stmt =
                     conn.createStatement()) {

            stmt.executeQuery(query);
        }
    }

    // =========================================================
    // LOAD RELATIONSHIPS
    // =========================================================

    private static int loadRelationships(
            Connection conn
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
                        "{source: " +
                                source +
                                ", target: " +
                                target +
                                "}"
                );

                if (batch.size() == BATCH_SIZE) {

                    insertRelationships(
                            conn,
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

            // Last batch
            if (!batch.isEmpty()) {

                insertRelationships(
                        conn,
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
            Connection conn,
            List<String> batch
    ) throws SQLException {

        String query =
                "SELECT * FROM cypher('" +
                        GRAPH_NAME +
                        "', $$" +

                        "UNWIND [" +
                        String.join(",", batch) +
                        "] AS rel " +

                        "MATCH (a:User {" +
                        "user_id: rel.source" +
                        "}) " +

                        "MATCH (b:User {" +
                        "user_id: rel.target" +
                        "}) " +

                        "CREATE (a)-[:FRIEND]->(b) " +

                        "RETURN count(rel)" +

                        "$$) AS (count agtype)";

        try (Statement stmt =
                     conn.createStatement()) {

            stmt.executeQuery(query);
        }
    }

    // =========================================================
    // VERIFICATION
    // =========================================================

    private static void verify(
            Connection conn
    ) throws SQLException {

        String usersQuery =
                "SELECT * FROM cypher('" +
                        GRAPH_NAME +
                        "', $$" +
                        "MATCH (u:User) " +
                        "RETURN count(u)" +
                        "$$) AS (count agtype)";

        String relationshipsQuery =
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
                     conn.createStatement()) {

            System.out.println("Users response:");

            try (ResultSet rs =
                         stmt.executeQuery(usersQuery)) {

                while (rs.next()) {
                    System.out.println(
                            rs.getString(1)
                    );
                }
            }

            System.out.println(
                    "Relationships response:"
            );

            try (ResultSet rs =
                         stmt.executeQuery(
                                 relationshipsQuery
                         )) {

                while (rs.next()) {
                    System.out.println(
                            rs.getString(1)
                    );
                }
            }
        }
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

        if (value.startsWith("\"")
                && value.endsWith("\"")) {

            value = value.substring(
                    1,
                    value.length() - 1
            );
        }

        value = value.replace(
                "\"\"",
                "\""
        );

        // Escape single quotes for Cypher
        value = value.replace(
                "'",
                "\\'"
        );

        return "'" + value + "'";
    }
}