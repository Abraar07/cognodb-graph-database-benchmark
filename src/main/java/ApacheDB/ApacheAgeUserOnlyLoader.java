package ApacheDB;

import java.io.BufferedReader;
import java.io.FileReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

public class ApacheAgeUserOnlyLoader {

    private static final String URL =
            "jdbc:postgresql://localhost:5455/pokec?options=-c%20TimeZone%3DUTC";

    private static final String USER = "ageuser";
    private static final String PASSWORD = "benchmark";

    // Temporary graph ONLY
    private static final String GRAPH_NAME =
            "age_user_load_test";

    // Correct project-relative path
    private static final String CSV_PATH =
            "data/benchmark/pokec-150k-users.csv";

    public static void main(String[] args) {

        // Fix Asia/Calcutta timezone issue
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));

        try (Connection conn =
                     DriverManager.getConnection(
                             URL,
                             USER,
                             PASSWORD)) {

            System.out.println("Connected to Apache AGE!");

            // ==========================================
            // 1. LOAD AGE
            // ==========================================

            try (Statement stmt = conn.createStatement()) {

                stmt.execute("LOAD 'age'");

                stmt.execute(
                        "SET search_path = ag_catalog, \"$user\", public"
                );
            }

            System.out.println("AGE extension loaded!");

            // ==========================================
            // 2. REMOVE OLD TEMPORARY GRAPH
            // ==========================================

            try (Statement stmt = conn.createStatement()) {

                try {

                    stmt.execute(
                            "SELECT drop_graph('" +
                                    GRAPH_NAME +
                                    "', true)"
                    );

                    System.out.println(
                            "Old temporary graph removed."
                    );

                } catch (SQLException e) {

                    if (e.getMessage() != null &&
                            e.getMessage()
                                    .toLowerCase()
                                    .contains("does not exist")) {

                        // Nothing to remove
                    } else {
                        throw e;
                    }
                }
            }

            // ==========================================
            // 3. CREATE FRESH TEMPORARY GRAPH
            // ==========================================

            try (Statement stmt = conn.createStatement()) {

                stmt.execute(
                        "SELECT create_graph('" +
                                GRAPH_NAME +
                                "')"
                );
            }

            System.out.println(
                    "Temporary graph created: " +
                            GRAPH_NAME
            );

            // ==========================================
            // 4. LOAD USERS ONLY
            // ==========================================

            long startTime = System.nanoTime();

            int usersLoaded = loadUsers(conn);

            long endTime = System.nanoTime();

            double userLoadingTime =
                    (endTime - startTime)
                            / 1_000_000_000.0;

            double usersPerSecond =
                    usersLoaded / userLoadingTime;

            // ==========================================
            // 5. PRINT LOADING RESULTS
            // ==========================================

            System.out.println();

            System.out.println(
                    "========== USER LOADING COMPLETE =========="
            );

            System.out.println(
                    "Users loaded: " +
                            usersLoaded
            );

            System.out.printf(
                    "User loading time: %.3f seconds%n",
                    userLoadingTime
            );

            System.out.printf(
                    "User loading throughput: %.2f users/sec%n",
                    usersPerSecond
            );

            // ==========================================
            // 6. VERIFY USER COUNT
            // ==========================================

            System.out.println();

            System.out.println(
                    "========== VERIFICATION =========="
            );

            String verifyQuery =
                    "SELECT * FROM cypher('" +
                            GRAPH_NAME +
                            "', $$" +
                            "MATCH (u:User) " +
                            "RETURN count(u)" +
                            "$$) AS (count agtype)";

            try (Statement stmt =
                         conn.createStatement();
                 ResultSet rs =
                         stmt.executeQuery(verifyQuery)) {

                if (rs.next()) {

                    System.out.println(
                            "Users in temporary graph: " +
                                    rs.getString(1)
                    );
                }
            }

            // ==========================================
            // 7. DELETE TEMPORARY GRAPH
            // ==========================================

            System.out.println();

            System.out.println(
                    "========== CLEANUP =========="
            );

            try (Statement stmt =
                         conn.createStatement()) {

                stmt.execute(
                        "SELECT drop_graph('" +
                                GRAPH_NAME +
                                "', true)"
                );
            }

            System.out.println(
                    "Temporary graph deleted!"
            );

            System.out.println(
                    "Original graph 'pokec_graph' was NOT modified."
            );

        } catch (Exception e) {

            e.printStackTrace();
        }
    }

    // =================================================
    // LOAD USERS ONLY
    // =================================================

    private static int loadUsers(
            Connection conn
    ) throws Exception {

        int count = 0;

        try (BufferedReader br =
                     new BufferedReader(
                             new FileReader(CSV_PATH))) {

            // Skip CSV header
            br.readLine();

            String line;

            while ((line = br.readLine()) != null) {

                String[] data =
                        parseCsvLine(line);

                if (data.length < 4) {

                    System.out.println(
                            "Skipping invalid row: " +
                                    line
                    );

                    continue;
                }

                // ======================================
                // USER ID
                // ======================================

                int userId =
                        Integer.parseInt(
                                data[0].trim()
                        );

                // ======================================
                // AGE
                // ======================================

                String ageValue =
                        data[1].trim();

                // ======================================
                // GENDER
                // ======================================

                String genderValue =
                        data[2].trim();

                // ======================================
                // REGION
                // ======================================

                String region =
                        data[3]
                                .trim()
                                .replace("\\", "\\\\")
                                .replace("\"", "\\\"");

                // ======================================
                // BUILD CYPHER PROPERTY MAP
                // ======================================

                StringBuilder properties =
                        new StringBuilder();

                properties
                        .append("user_id: ")
                        .append(userId);

                // AGE
                if (ageValue.isEmpty()
                        || ageValue.equalsIgnoreCase("null")) {

                    properties.append(
                            ", age: null"
                    );

                } else {

                    properties
                            .append(", age: ")
                            .append(
                                    Integer.parseInt(
                                            ageValue
                                    )
                            );
                }

                // GENDER
                if (genderValue.isEmpty()
                        || genderValue.equalsIgnoreCase("null")) {

                    properties.append(
                            ", gender: null"
                    );

                } else {

                    properties
                            .append(", gender: ")
                            .append(
                                    Integer.parseInt(
                                            genderValue
                                    )
                            );
                }

                // REGION
                properties
                        .append(", region: \"")
                        .append(region)
                        .append("\"");

                // ======================================
                // CREATE USER
                // ======================================

                String query =
                        "SELECT * FROM cypher('" +
                                GRAPH_NAME +
                                "', $$" +
                                "CREATE (u:User {" +
                                properties +
                                "})" +
                                "$$) AS (u agtype)";

                try (Statement stmt =
                             conn.createStatement()) {

                    stmt.executeQuery(query);
                }

                count++;

                // Progress
                if (count % 1000 == 0 ||
                        count == 237653) {

                    System.out.println(
                            "Users loaded: " +
                                    count
                    );
                }
            }
        }

        return count;
    }

    // =================================================
    // SIMPLE CSV PARSER
    // Handles commas inside quoted fields
    // =================================================

    private static String[] parseCsvLine(
            String line
    ) {

        List<String> fields =
                new ArrayList<>();

        StringBuilder current =
                new StringBuilder();

        boolean insideQuotes = false;

        for (int i = 0;
             i < line.length();
             i++) {

            char c =
                    line.charAt(i);

            if (c == '"') {

                // Handle escaped quotes ("")
                if (insideQuotes &&
                        i + 1 < line.length() &&
                        line.charAt(i + 1) == '"') {

                    current.append('"');
                    i++;

                } else {

                    insideQuotes =
                            !insideQuotes;
                }

            } else if (c == ',' &&
                    !insideQuotes) {

                fields.add(
                        current.toString()
                );

                current.setLength(0);

            } else {

                current.append(c);
            }
        }

        // Add final field
        fields.add(
                current.toString()
        );

        return fields.toArray(
                new String[0]
        );
    }
}