package FolkorDB;

import com.falkordb.Driver;
import com.falkordb.FalkorDB;
import com.falkordb.Graph;

public class FalkorDBBasicQueries {

    public static void main(String[] args) {

        Driver driver = FalkorDB.driver(
                "localhost",
                6379
        );

        Graph graph = driver.graph("pokec");

        System.out.println("Connected to FalkorDB!");

        // 1. User count
        runQuery(
                graph,
                "MATCH (u:User) RETURN count(u) AS count",
                "User count"
        );

        // 2. Relationship count
        runQuery(
                graph,
                "MATCH ()-[r:FRIEND]->() RETURN count(r) AS count",
                "Relationship count"
        );

        // 3. Point lookup
        runQuery(
                graph,
                """
                MATCH (u:User {user_id: 78849})
                RETURN u
                """,
                "Point lookup"
        );

        // 4. 1-hop traversal
        runQuery(
                graph,
                """
                MATCH (u:User {user_id: 78849})
                      -[:FRIEND]->(v)
                RETURN v
                LIMIT 10
                """,
                "1-hop traversal"
        );

        // 5. 2-hop traversal
        runQuery(
                graph,
                """
                MATCH (u:User {user_id: 78849})
                      -[:FRIEND]->()
                      -[:FRIEND]->(v)
                RETURN v
                LIMIT 10
                """,
                "2-hop traversal"
        );

        // 6. Aggregation
        runQuery(
                graph,
                """
                MATCH (u:User)
                RETURN count(u) AS users,
                       avg(u.age) AS averageAge
                """,
                "Aggregation"
        );

        // 7. Group-by gender
        runQuery(
                graph,
                """
                MATCH (u:User)
                RETURN u.gender AS gender,
                       count(u) AS count
                ORDER BY gender
                """,
                "Group-by gender"
        );
    }

    private static void runQuery(
            Graph graph,
            String query,
            String testName
    ) {

        System.out.println();
        System.out.println(
                "========== " + testName + " =========="
        );

        try {

            var result = graph.query(query);

            System.out.println(result);

            System.out.println("✅ Query executed");

        } catch (Exception e) {

            System.out.println("❌ Query failed");
            e.printStackTrace();
        }
    }
}
