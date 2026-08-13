package CongoDB;

import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.neo4j.driver.Session;

public class CognoDBTest {

    public static void main(String[] args) {

        String uri = System.getenv("COGNODB_URI");
        String username = System.getenv("COGNODB_USERNAME");
        String password = System.getenv("COGNODB_PASSWORD");

        try (Driver driver = GraphDatabase.driver(
                uri,
                AuthTokens.basic(username, password))) {

            // Check that we can actually connect
            driver.verifyConnectivity();

            System.out.println("Connected to CognoDB!");

            try (Session session = driver.session()) {

                // First Cypher query
                var result = session.run("RETURN 1 AS test");

                var record = result.single();

                System.out.println("Query result: " + record.get("test").asInt());
            }
        }
    }
}