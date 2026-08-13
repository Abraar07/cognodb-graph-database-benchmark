package ApacheDB;

import java.sql.*;
import java.util.TimeZone;

public class ApacheAgeTest {

    private static final String URL =
            "jdbc:postgresql://localhost:5455/pokec?options=-c%20TimeZone%3DUTC";

    private static final String USER = "ageuser";
    private static final String PASSWORD = "benchmark";

    private static final String GRAPH_NAME = "java_test_graph";

    public static void main(String[] args) {

        // Force Java/JDBC to use a PostgreSQL-compatible timezone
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
            // 2. Create test graph
            // ==========================================

            try (Statement stmt = conn.createStatement()) {

                try {

                    stmt.execute(
                            "SELECT create_graph('" +
                                    GRAPH_NAME +
                                    "')"
                    );

                    System.out.println("Graph created!");

                } catch (SQLException e) {

                    if (e.getMessage()
                            .toLowerCase()
                            .contains("already exists")) {

                        System.out.println(
                                "Graph already exists!"
                        );

                    } else {
                        throw e;
                    }
                }
            }

            // ==========================================
            // 3. Create node
            // ==========================================

            String createNode =
                    "SELECT * FROM cypher('" +
                            GRAPH_NAME +
                            "', $$" +
                            "CREATE (u:User {user_id: 1, age: 25}) " +
                            "RETURN u" +
                            "$$) AS (u agtype)";

            executeQuery(
                    conn,
                    createNode,
                    "Node created!"
            );

            // ==========================================
            // 4. Read node
            // ==========================================

            String readNode =
                    "SELECT * FROM cypher('" +
                            GRAPH_NAME +
                            "', $$" +
                            "MATCH (u:User {user_id: 1}) " +
                            "RETURN u" +
                            "$$) AS (u agtype)";

            executeQuery(
                    conn,
                    readNode,
                    "Node query executed!"
            );

            // ==========================================
            // 5. Create relationship
            // ==========================================

            String createRelationship =
                    "SELECT * FROM cypher('" +
                            GRAPH_NAME +
                            "', $$" +
                            "CREATE (a:User {user_id: 2}), " +
                            "(b:User {user_id: 3}), " +
                            "(a)-[:FRIEND]->(b) " +
                            "RETURN a, b" +
                            "$$) AS (a agtype, b agtype)";

            executeQuery(
                    conn,
                    createRelationship,
                    "Relationship created!"
            );

            // ==========================================
            // 6. 1-hop traversal
            // ==========================================

            String traversal =
                    "SELECT * FROM cypher('" +
                            GRAPH_NAME +
                            "', $$" +
                            "MATCH (a:User {user_id: 2})" +
                            "-[:FRIEND]->(b) " +
                            "RETURN b" +
                            "$$) AS (b agtype)";

            executeQuery(
                    conn,
                    traversal,
                    "1-hop traversal executed!"
            );

        } catch (Exception e) {

            System.err.println(
                    "Apache AGE test failed:"
            );

            e.printStackTrace();
        }
    }

    private static void executeQuery(
            Connection conn,
            String query,
            String message
    ) throws SQLException {

        try (Statement stmt =
                     conn.createStatement();

             ResultSet rs =
                     stmt.executeQuery(query)) {

            System.out.println(message);

            while (rs.next()) {

                System.out.println(
                        rs.getString(1)
                );
            }
        }
    }
}