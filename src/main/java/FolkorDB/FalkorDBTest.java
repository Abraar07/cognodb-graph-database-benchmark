package FolkorDB;

import redis.clients.jedis.Jedis;

public class FalkorDBTest {

    public static void main(String[] args) {

        try (Jedis jedis = new Jedis("localhost", 6379)) {

            String response = jedis.ping();

            System.out.println(
                    "Connected to FalkorDB!"
            );

            System.out.println(
                    "Ping response: " + response
            );
        }
    }
}