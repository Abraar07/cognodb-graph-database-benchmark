package MemographDB;

import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.neo4j.driver.Session;

public class MemgraphTest {

    public static void main(String[] args) {

        String uri = "bolt://localhost:7687";

        try (Driver driver = GraphDatabase.driver(
                uri,
                AuthTokens.none())) {

            driver.verifyConnectivity();

            System.out.println("Connected to Memgraph!");

            try (Session session = driver.session()) {

                var result = session.run("RETURN 1 AS test");

                var record = result.single();

                System.out.println(
                        "Query result: " + record.get("test").asInt()
                );
            }
        }
    }
}