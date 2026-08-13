package FolkorDB;

import com.falkordb.Driver;
import com.falkordb.FalkorDB;
import com.falkordb.Graph;

public class FalkorDBGraphTest {

    public static void main(String[] args) {

        Driver driver = FalkorDB.driver(
                "localhost",
                6379
        );

        Graph graph = driver.graph("pokec_test");

        System.out.println(
                "Connected to FalkorDB graph!"
        );

        // Create a node
        graph.query(
                "CREATE (:User {user_id: 1, age: 25})"
        );

        System.out.println(
                "Node created!"
        );

        // Read the node
        var result = graph.query(
                "MATCH (u:User {user_id: 1}) RETURN u"
        );

        System.out.println(
                "Node query executed!"
        );

        System.out.println(result);

        // Create two users and a relationship
        graph.query(
                "CREATE (a:User {user_id: 2}), " +
                        "(b:User {user_id: 3}), " +
                        "(a)-[:FRIEND]->(b)"
        );

        System.out.println(
                "Relationship created!"
        );

        // Traverse
        var traversal = graph.query(
                "MATCH (a:User {user_id: 2})" +
                        "-[:FRIEND]->(b) " +
                        "RETURN b"
        );

        System.out.println(
                "1-hop traversal executed!"
        );

        System.out.println(traversal);
    }
}