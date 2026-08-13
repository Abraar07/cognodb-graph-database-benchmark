package ArcadeDB;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Base64;

public class ArcadeDBBasicQueries {

    private static final String URL =
            "http://localhost:2480/api/v1/command/pokec";

    private static final String USER = "root";
    private static final String PASSWORD = "benchmark";

    private static final HttpClient CLIENT =
            HttpClient.newHttpClient();

    public static void main(String[] args) throws Exception {

        String auth = Base64.getEncoder()
                .encodeToString(
                        (USER + ":" + PASSWORD).getBytes()
                );

        System.out.println("Connected to ArcadeDB!");

        // 1. Count users
        runQuery(
                auth,
                "MATCH (u:User) RETURN count(u) AS count",
                "User count"
        );

        // 2. Count relationships
        runQuery(
                auth,
                "MATCH ()-[r:FRIEND]->() RETURN count(r) AS count",
                "Relationship count"
        );

        // 3. Point lookup
        runQuery(
                auth,
                """
                MATCH (u:User {user_id: 78849})
                RETURN u
                """,
                "Point lookup"
        );

        // 4. 1-hop traversal
        runQuery(
                auth,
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
                auth,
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
                auth,
                """
                MATCH (u:User)
                RETURN count(u) AS users,
                       avg(u.age) AS averageAge
                """,
                "Aggregation"
        );

        // 7. Group-by gender
        runQuery(
                auth,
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
            String auth,
            String query,
            String testName
    ) throws Exception {

        String body =
                "{"
                        + "\"language\":\"opencypher\","
                        + "\"command\":\""
                        + escapeJson(query)
                        + "\""
                        + "}";

        HttpRequest request =
                HttpRequest.newBuilder()
                        .uri(URI.create(URL))
                        .header(
                                "Authorization",
                                "Basic " + auth
                        )
                        .header(
                                "Content-Type",
                                "application/json"
                        )
                        .POST(
                                HttpRequest.BodyPublishers
                                        .ofString(body)
                        )
                        .build();

        HttpResponse<String> response =
                CLIENT.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

        System.out.println();
        System.out.println(
                "========== " + testName + " =========="
        );

        System.out.println(
                "HTTP Status: " +
                        response.statusCode()
        );

        System.out.println(
                response.body()
        );

        if (response.statusCode() < 200 ||
                response.statusCode() >= 300) {

            System.out.println(
                    "❌ Query failed"
            );
        } else {
            System.out.println(
                    "✅ Query executed"
            );
        }
    }

    private static String escapeJson(
            String value
    ) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t");
    }
}