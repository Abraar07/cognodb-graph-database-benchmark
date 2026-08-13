package ApacheDB;

import java.sql.*;
import java.util.TimeZone;

public class ApacheAgeQueryTest {

    private static final String URL =
            "jdbc:postgresql://localhost:5455/pokec?options=-c%20TimeZone%3DUTC";

    private static final String USER = "ageuser";
    private static final String PASSWORD = "benchmark";

    private static final String GRAPH_NAME = "pokec_graph";

    public static void main(String[] args) {

        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));

        try (Connection conn =
                     DriverManager.getConnection(
                             URL, USER, PASSWORD)) {

            System.out.println("Connected to Apache AGE!");

            try (Statement stmt = conn.createStatement()) {
                stmt.execute("LOAD 'age'");
                stmt.execute(
                        "SET search_path = ag_catalog, \"$user\", public"
                );
            }

            // ==========================================
            // 1. User count
            // ==========================================

            System.out.println("\n========== User count ==========");

            executeQuery(
                    conn,
                    "SELECT * FROM cypher('" + GRAPH_NAME + "', $$" +
                            "MATCH (u:User) " +
                            "RETURN count(u)" +
                            "$$) AS (count agtype)"
            );

            // ==========================================
            // 2. Relationship count
            // ==========================================

            System.out.println("\n========== Relationship count ==========");

            executeQuery(
                    conn,
                    "SELECT * FROM cypher('" + GRAPH_NAME + "', $$" +
                            "MATCH ()-[r:FRIEND]->() " +
                            "RETURN count(r)" +
                            "$$) AS (count agtype)"
            );

            // ==========================================
            // 3. Point lookup
            // ==========================================

            System.out.println("\n========== Point lookup ==========");

            executeQuery(
                    conn,
                    "SELECT * FROM cypher('" + GRAPH_NAME + "', $$" +
                            "MATCH (u:User {user_id: 78849}) " +
                            "RETURN u" +
                            "$$) AS (u agtype)"
            );

            // ==========================================
            // 4. 1-hop traversal
            // ==========================================

            System.out.println("\n========== 1-hop traversal ==========");

            executeQuery(
                    conn,
                    "SELECT * FROM cypher('" + GRAPH_NAME + "', $$" +
                            "MATCH (u:User {user_id: 78849})" +
                            "-[:FRIEND]->(v) " +
                            "RETURN v" +
                            "$$) AS (v agtype)"
            );

            // ==========================================
            // 5. 2-hop traversal
            // ==========================================

            System.out.println("\n========== 2-hop traversal ==========");

            executeQuery(
                    conn,
                    "SELECT * FROM cypher('" + GRAPH_NAME + "', $$" +
                            "MATCH (u:User {user_id: 78849})" +
                            "-[:FRIEND]->()-[:FRIEND]->(v) " +
                            "RETURN v" +
                            "$$) AS (v agtype)"
            );

            // ==========================================
            // 6. Aggregation
            // ==========================================

            System.out.println("\n========== Aggregation ==========");

            executeQuery(
                    conn,
                    "SELECT * FROM cypher('" + GRAPH_NAME + "', $$" +
                            "MATCH (u:User) " +
                            "RETURN count(u), avg(u.age)" +
                            "$$) AS (users agtype, averageAge agtype)"
            );

            // ==========================================
            // 7. Group by gender
            // ==========================================

            System.out.println("\n========== Group-by gender ==========");

            executeQuery(
                    conn,
                    "SELECT * FROM cypher('" + GRAPH_NAME + "', $$" +
                            "MATCH (u:User) " +
                            "RETURN u.gender, count(u)" +
                            "$$) AS (gender agtype, count agtype)"
            );

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void executeQuery(
            Connection conn,
            String query
    ) throws SQLException {

        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {

            while (rs.next()) {

                int columns =
                        rs.getMetaData().getColumnCount();

                for (int i = 1; i <= columns; i++) {

                    System.out.print(
                            rs.getString(i)
                    );

                    if (i < columns) {
                        System.out.print(" | ");
                    }
                }

                System.out.println();
            }
        }

        System.out.println("✅ Query executed");
    }
}