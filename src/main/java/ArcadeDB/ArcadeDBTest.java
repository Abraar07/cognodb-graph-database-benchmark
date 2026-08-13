package ArcadeDB;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class ArcadeDBTest {

    public static void main(String[] args) throws Exception {

        String url = "http://localhost:2480/api/v1/server";

        HttpClient client = HttpClient.newHttpClient();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header(
                        "Authorization",
                        "Basic " +
                                java.util.Base64.getEncoder()
                                        .encodeToString(
                                                "root:benchmark"
                                                        .getBytes()
                                        )
                )
                .GET()
                .build();

        HttpResponse<String> response =
                client.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

        System.out.println(
                "HTTP Status: " +
                        response.statusCode()
        );

        System.out.println(
                "ArcadeDB response:"
        );

        System.out.println(
                response.body()
        );
    }
}