package ArcadeDB;

import benchmark.BenchmarkResult;
import benchmark.DatabaseBenchmark;
import benchmark.LatencyResult;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ArcadeDBBenchmark implements DatabaseBenchmark {

    private static final String COMMAND_URL =
            "http://localhost:2480/api/v1/command/pokec";

    private static final String QUERY_URL =
            "http://localhost:2480/api/v1/query/pokec";

    private static final String USER = "root";
    private static final String PASSWORD = "benchmark";

    private static final int WARMUP = 20;
    private static final int ITERATIONS = 100;

    private static final int CONCURRENCY = 20;
    private static final int READ_PERCENT = 80;
    private static final int WRITE_PERCENT = 20;
    private static final int MIXED_DURATION = 10;

    private final HttpClient client =
            HttpClient.newHttpClient();

    private String auth;


    // =========================================================
    // DATABASE
    // =========================================================

    @Override
    public String getDatabaseName() {
        return "ArcadeDB";
    }


    // =========================================================
    // CONNECTION
    // =========================================================

    @Override
    public void connect() {

        auth = Base64.getEncoder()
                .encodeToString(
                        (USER + ":" + PASSWORD)
                                .getBytes()
                );

        System.out.println(
                "Connected to ArcadeDB!"
        );
    }


    // =========================================================
    // CLOSE
    // =========================================================

    @Override
    public void close() {

        System.out.println(
                "ArcadeDB connection closed."
        );
    }


    // =========================================================
    // 1-HOP
    // =========================================================

    @Override
    public LatencyResult benchmarkOneHop(
            List<Integer> startNodes)
            throws Exception {

        return runLatency(
                "1-Hop",
                """
                MATCH (u:User {user_id: %d})
                      -[:FRIEND]->(v)
                RETURN v
                """,
                startNodes
        );
    }


    // =========================================================
    // 2-HOP
    // =========================================================

    @Override
    public LatencyResult benchmarkTwoHop(
            List<Integer> startNodes)
            throws Exception {

        return runLatency(
                "2-Hop",
                """
                MATCH (u:User {user_id: %d})
                      -[:FRIEND]->()
                      -[:FRIEND]->(v)
                RETURN v
                """,
                startNodes
        );
    }


    // =========================================================
    // 3-HOP
    // =========================================================

    @Override
    public LatencyResult benchmarkThreeHop(
            List<Integer> startNodes)
            throws Exception {

        return runLatency(
                "3-Hop",
                """
                MATCH (u:User {user_id: %d})
                      -[:FRIEND]->()
                      -[:FRIEND]->()
                      -[:FRIEND]->(v)
                RETURN v
                """,
                startNodes
        );
    }


    // =========================================================
    // POINT LOOKUP
    // =========================================================

    @Override
    public LatencyResult benchmarkPointLookup(
            List<Integer> userIds)
            throws Exception {

        return runLatency(
                "Point Lookup",
                """
                MATCH (u:User {user_id: %d})
                RETURN u
                """,
                userIds
        );
    }


    // =========================================================
    // INDEXED LOOKUP
    // =========================================================

    @Override
    public LatencyResult benchmarkIndexedLookup(
            List<Integer> userIds)
            throws Exception {

        createIndex();

        return runLatency(
                "Indexed Lookup",
                """
                MATCH (u:User)
                WHERE u.user_id = %d
                RETURN u
                """,
                userIds
        );
    }


    // =========================================================
    // CREATE INDEX
    // =========================================================

    private void createIndex()
            throws Exception {

        try {

            sendQuery(
                    "CREATE INDEX ON :User(user_id)"
            );

            System.out.println(
                    "ArcadeDB user_id index ready."
            );

        } catch (Exception e) {

            System.out.println(
                    "ArcadeDB index already exists " +
                            "or could not be created: " +
                            e.getMessage()
            );
        }
    }


    // =========================================================
    // AGGREGATION
    // =========================================================

    @Override
    public LatencyResult benchmarkAggregation()
            throws Exception {

        return runAggregation(
                "Aggregation",
                """
                MATCH (u:User)
                RETURN count(u)
                """
        );
    }


    // =========================================================
    // COMMON LATENCY
    // =========================================================

    private LatencyResult runLatency(
            String name,
            String queryTemplate,
            List<Integer> ids)
            throws Exception {

        LatencyResult result =
                new LatencyResult();

        System.out.println();
        System.out.println(
                "========== " + name + " =========="
        );

        // Warm-up
        for (int i = 0;
             i < WARMUP;
             i++) {

            int id =
                    ids.get(i % ids.size());

            try {

                sendQuery(
                        String.format(
                                queryTemplate,
                                id
                        )
                );

            } catch (Exception ignored) {
            }
        }

        // Measurement
        for (int i = 0;
             i < ITERATIONS;
             i++) {

            int id =
                    ids.get(i % ids.size());

            long start =
                    System.nanoTime();

            try {

                sendQuery(
                        String.format(
                                queryTemplate,
                                id
                        )
                );

                long end =
                        System.nanoTime();

                result.addLatency(
                        (end - start)
                                / 1_000_000.0
                );

            } catch (Exception e) {

                result.recordFailure();
            }
        }

        printResult(
                name,
                result
        );

        return result;
    }


    // =========================================================
    // AGGREGATION
    // =========================================================

    private LatencyResult runAggregation(
            String name,
            String query)
            throws Exception {

        LatencyResult result =
                new LatencyResult();

        System.out.println();
        System.out.println(
                "========== " + name + " =========="
        );

        for (int i = 0;
             i < WARMUP;
             i++) {

            try {
                sendQuery(query);
            } catch (Exception ignored) {
            }
        }

        for (int i = 0;
             i < ITERATIONS;
             i++) {

            long start =
                    System.nanoTime();

            try {

                sendQuery(query);

                long end =
                        System.nanoTime();

                result.addLatency(
                        (end - start)
                                / 1_000_000.0
                );

            } catch (Exception e) {

                result.recordFailure();
            }
        }

        printResult(
                name,
                result
        );

        return result;
    }


    // =========================================================
    // SEND CYPHER QUERY
    // =========================================================

    private String sendQuery(
            String query)
            throws Exception {

        return sendRequest(
                COMMAND_URL,
                "opencypher",
                query
        );
    }


    // =========================================================
    // SEND SQL QUERY
    // =========================================================

    private String sendSqlQuery(
            String query)
            throws Exception {

        return sendRequest(
                QUERY_URL,
                "sql",
                query
        );
    }


    // =========================================================
    // HTTP REQUEST
    // =========================================================

    private String sendRequest(
            String url,
            String language,
            String query)
            throws Exception {

        String body =
                "{"
                        + "\"language\":\""
                        + language
                        + "\","
                        + "\"command\":\""
                        + escapeJson(query)
                        + "\""
                        + "}";

        HttpRequest request =
                HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header(
                                "Authorization",
                                "Basic " + auth
                        )
                        .header(
                                "Content-Type",
                                "application/json"
                        )
                        .POST(
                                HttpRequest
                                        .BodyPublishers
                                        .ofString(body)
                        )
                        .build();

        HttpResponse<String> response =
                client.send(
                        request,
                        HttpResponse
                                .BodyHandlers
                                .ofString()
                );

        if (response.statusCode() < 200 ||
                response.statusCode() >= 300) {

            throw new RuntimeException(
                    "HTTP " +
                            response.statusCode() +
                            ": " +
                            response.body()
            );
        }

        return response.body();
    }


    // =========================================================
    // MIXED WORKLOAD
    // =========================================================

    @Override
    public BenchmarkResult benchmarkMixedWorkload()
            throws Exception {

        System.out.println();
        System.out.println(
                "========== MIXED READ/WRITE WORKLOAD =========="
        );

        ExecutorService executor =
                Executors.newFixedThreadPool(
                        CONCURRENCY
                );

        AtomicInteger successful =
                new AtomicInteger();

        AtomicInteger failed =
                new AtomicInteger();

        CountDownLatch startLatch =
                new CountDownLatch(1);

        List<Integer> nodes =
                generateTestStartNodes();

        long start =
                System.nanoTime();

        long endTime =
                start +
                        TimeUnit.SECONDS.toNanos(
                                MIXED_DURATION
                        );

        for (int worker = 0;
             worker < CONCURRENCY;
             worker++) {

            final int workerId =
                    worker;

            executor.submit(() -> {

                try {

                    startLatch.await();

                    int counter = 0;

                    while (System.nanoTime()
                            < endTime) {

                        boolean read =
                                (counter++ % 100)
                                        < READ_PERCENT;

                        try {

                            if (read) {

                                int userId =
                                        nodes.get(
                                                workerId
                                                        % nodes.size()
                                        );

                                sendQuery(
                                        String.format(
                                                """
                                                MATCH (u:User {
                                                    user_id: %d
                                                })
                                                RETURN u
                                                """,
                                                userId
                                        )
                                );

                            } else {

                                int id =
                                        workerId *
                                                100000 +
                                                counter;

                                sendQuery(
                                        String.format(
                                                """
                                                CREATE (n:BenchmarkTemp {
                                                    id: %d
                                                })
                                                """,
                                                id
                                        )
                                );

                                sendQuery(
                                        String.format(
                                                """
                                                MATCH (n:BenchmarkTemp {
                                                    id: %d
                                                })
                                                DELETE n
                                                """,
                                                id
                                        )
                                );
                            }

                            successful.incrementAndGet();

                        } catch (Exception e) {

                            failed.incrementAndGet();
                        }
                    }

                } catch (Exception e) {

                    failed.incrementAndGet();
                }
            });
        }

        startLatch.countDown();

        executor.shutdown();

        executor.awaitTermination(
                MIXED_DURATION + 5,
                TimeUnit.SECONDS
        );

        double elapsed =
                (System.nanoTime() - start)
                        / 1_000_000_000.0;

        int total =
                successful.get()
                        + failed.get();

        double throughput =
                total / elapsed;

        System.out.println(
                "Concurrency: " +
                        CONCURRENCY
        );

        System.out.println(
                "Read percentage: " +
                        READ_PERCENT + "%"
        );

        System.out.println(
                "Write percentage: " +
                        WRITE_PERCENT + "%"
        );

        System.out.println(
                "Total operations: " +
                        total
        );

        System.out.println(
                "Successful operations: " +
                        successful.get()
        );

        System.out.println(
                "Failed operations: " +
                        failed.get()
        );

        System.out.printf(
                "Mixed workload throughput: %.2f ops/sec%n",
                throughput
        );

        BenchmarkResult result =
                new BenchmarkResult(
                        getDatabaseName()
                );

        result.setMixedWorkloadThroughput(
                throughput
        );

        result.setMixedWorkloadConcurrency(
                CONCURRENCY
        );

        result.setMixedWorkloadSuccessful(
                successful.get()
        );

        result.setMixedWorkloadFailed(
                failed.get()
        );

        result.setReadPercentage(
                READ_PERCENT
        );

        result.setWritePercentage(
                WRITE_PERCENT
        );

        return result;
    }


    // =========================================================
    // FOOTPRINT
    // =========================================================

    @Override
    public void collectFootprint(
            BenchmarkResult result)
            throws Exception {

        System.out.println();
        System.out.println(
                "========== FOOTPRINT =========="
        );

        // -----------------------------------------------------
        // STORAGE
        // -----------------------------------------------------

        try {

            String response =
                    sendSqlQuery(
                            "SELECT size FROM schema:database"
                    );

            System.out.println(
                    "ArcadeDB database information:"
            );

            System.out.println(response);

            Matcher matcher =
                    Pattern.compile(
                            "\"size\"\\s*:\\s*(\\d+)"
                    ).matcher(response);

            if (matcher.find()) {

                long bytes =
                        Long.parseLong(
                                matcher.group(1)
                        );

                double sizeMb =
                        bytes /
                                (1024.0 * 1024.0);

                result.setStorageSizeMb(
                        sizeMb
                );

                System.out.printf(
                        "Storage size: %.2f MB%n",
                        sizeMb
                );

            } else {

                System.out.println(
                        "Storage size: NOT OBSERVABLE"
                );
            }

        } catch (Exception e) {

            System.out.println(
                    "Storage size: NOT OBSERVABLE"
            );

            System.out.println(
                    "Storage measurement error: " +
                            e.getMessage()
            );
        }


        // -----------------------------------------------------
        // MEMORY
        // -----------------------------------------------------

        try {

            HttpRequest request =
                    HttpRequest.newBuilder()
                            .uri(
                                    URI.create(
                                            "http://localhost:2480/prometheus"
                                    )
                            )
                            .header(
                                    "Authorization",
                                    "Basic " + auth
                            )
                            .GET()
                            .build();

            HttpResponse<String> response =
                    client.send(
                            request,
                            HttpResponse
                                    .BodyHandlers
                                    .ofString()
                    );

            if (response.statusCode() >= 200 &&
                    response.statusCode() < 300) {

                String metrics =
                        response.body();

                Matcher matcher =
                        Pattern.compile(
                                "jvm_memory_used_bytes"
                                        + "(?:\\{[^}]*\\})?"
                                        + "\\s+([0-9.Ee+-]+)"
                        ).matcher(metrics);

                double totalBytes = 0;

                while (matcher.find()) {

                    totalBytes +=
                            Double.parseDouble(
                                    matcher.group(1)
                            );
                }

                if (totalBytes > 0) {

                    double memoryMb =
                            totalBytes /
                                    (1024.0 * 1024.0);

                    result.setMemoryUsageMb(
                            memoryMb
                    );

                    result.setMemoryObservable(
                            true
                    );

                    System.out.printf(
                            "Memory usage: %.2f MB%n",
                            memoryMb
                    );

                } else {

                    result.setMemoryObservable(
                            false
                    );

                    System.out.println(
                            "Memory usage: NOT OBSERVABLE"
                    );
                }

            } else {

                result.setMemoryObservable(
                        false
                );

                System.out.println(
                        "Memory usage: NOT OBSERVABLE"
                );
            }

        } catch (Exception e) {

            result.setMemoryObservable(
                    false
            );

            System.out.println(
                    "Memory usage: NOT OBSERVABLE"
            );
        }
    }


    // =========================================================
    // PRINT
    // =========================================================

    private void printResult(
            String name,
            LatencyResult result) {

        System.out.printf(
                "%s -> P50: %.3f ms | " +
                        "P95: %.3f ms | " +
                        "Avg: %.3f ms | " +
                        "Success: %d | Failed: %d%n",

                name,
                result.getP50(),
                result.getP95(),
                result.getAverage(),
                result.getSuccessfulExecutions(),
                result.getFailedExecutions()
        );
    }


    // =========================================================
    // TEST NODES
    // =========================================================

    private static List<Integer>
    generateTestStartNodes() {

        return List.of(
                78849,
                11226,
                78414,
                818073,
                475717,
                919781,
                1065815,
                569862,
                371311,
                405395
        );
    }


    // =========================================================
    // JSON ESCAPE
    // =========================================================

    private static String escapeJson(
            String value) {

        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t");
    }


    // =========================================================
    // MAIN
    // =========================================================

    public static void main(
            String[] args) {

        ArcadeDBBenchmark benchmark =
                new ArcadeDBBenchmark();

        try {

            benchmark.connect();

            List<Integer> startNodes =
                    generateTestStartNodes();

            System.out.println(
                    "Start nodes: " +
                            startNodes
            );

            benchmark.benchmarkOneHop(
                    startNodes
            );

            benchmark.benchmarkTwoHop(
                    startNodes
            );

            benchmark.benchmarkThreeHop(
                    startNodes
            );

            benchmark.benchmarkPointLookup(
                    startNodes
            );

            benchmark.benchmarkIndexedLookup(
                    startNodes
            );

            benchmark.benchmarkAggregation();

            benchmark.benchmarkMixedWorkload();

            BenchmarkResult footprint =
                    new BenchmarkResult(
                            benchmark.getDatabaseName()
                    );

            benchmark.collectFootprint(
                    footprint
            );

        } catch (Exception e) {

            e.printStackTrace();

        } finally {

            benchmark.close();
        }
    }


    // =========================================================
    // INTERFACE
    // =========================================================

    @Override
    public BenchmarkResult benchmarkDataLoading()
            throws Exception {

        return new BenchmarkResult(
                getDatabaseName()
        );
    }
}