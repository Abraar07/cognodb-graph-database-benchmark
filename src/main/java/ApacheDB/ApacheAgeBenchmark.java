package ApacheDB;

import benchmark.BenchmarkResult;
import benchmark.DatabaseBenchmark;
import benchmark.LatencyResult;

import java.io.BufferedReader;
import java.io.FileReader;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class ApacheAgeBenchmark implements DatabaseBenchmark {

    // =========================================================
    // CONNECTION
    // =========================================================

    private static final String URL =
            "jdbc:postgresql://localhost:5455/pokec" +
                    "?options=-c%20TimeZone%3DUTC";

    private static final String USER = "ageuser";
    private static final String PASSWORD = "benchmark";

    private Connection connection;

    // =========================================================
    // GRAPH
    // =========================================================

    private static final String GRAPH =
            "pokec_graph";

    // =========================================================
    // CONFIGURATION
    // =========================================================

    private static final int WARMUP = 20;
    private static final int ITERATIONS = 100;

    private static final int CONCURRENCY = 20;
    private static final int READ_PERCENT = 80;
    private static final int WRITE_PERCENT = 20;
    private static final int MIXED_DURATION_SECONDS = 10;

    // =========================================================
    // DATABASE
    // =========================================================

    @Override
    public String getDatabaseName() {
        return "Apache AGE";
    }

    // =========================================================
    // CONNECTION
    // =========================================================

    @Override
    public void connect() throws Exception {

        TimeZone.setDefault(
                TimeZone.getTimeZone("UTC")
        );

        connection =
                DriverManager.getConnection(
                        URL,
                        USER,
                        PASSWORD
                );

        try (Statement stmt =
                     connection.createStatement()) {

            stmt.execute("LOAD 'age'");

            stmt.execute(
                    "SET search_path = ag_catalog, \"$user\", public"
            );
        }

        System.out.println(
                "Connected to Apache AGE!"
        );

        System.out.println(
                "AGE extension loaded!"
        );
    }

    // =========================================================
    // CLOSE
    // =========================================================

    @Override
    public void close() {

        if (connection != null) {

            try {

                connection.close();

                System.out.println(
                        "Apache AGE connection closed."
                );

            } catch (Exception e) {

                System.err.println(
                        "Error closing AGE connection: "
                                + e.getMessage()
                );
            }
        }
    }

    // =========================================================
    // DATA LOADING
    // =========================================================

    @Override
    public BenchmarkResult benchmarkDataLoading()
            throws Exception {

        return new BenchmarkResult(
                getDatabaseName()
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

    private void createIndex() {

        try (Statement stmt =
                     connection.createStatement()) {

            stmt.execute(
                    "CREATE INDEX IF NOT EXISTS " +
                            "user_user_id_idx " +
                            "ON :User(user_id)"
            );

            System.out.println(
                    "AGE user_id index ready."
            );

        } catch (Exception e) {

            System.out.println(
                    "AGE index already exists or " +
                            "could not be created: "
                            + e.getMessage()
            );
        }
    }

    // =========================================================
    // AGGREGATION
    // =========================================================

    @Override
    public LatencyResult benchmarkAggregation()
            throws Exception {

        String query =
                """
                MATCH (u:User)
                RETURN count(u) AS users,
                       avg(u.age) AS averageAge
                """;

        return runAggregation(
                "Aggregation",
                query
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

        // -----------------------------------------------------
        // WARM-UP
        // -----------------------------------------------------

        for (int i = 0;
             i < WARMUP;
             i++) {

            int id =
                    ids.get(
                            i % ids.size()
                    );

            try {

                executeQuery(
                        String.format(
                                queryTemplate,
                                id
                        )
                );

            } catch (Exception ignored) {
            }
        }

        // -----------------------------------------------------
        // MEASURE
        // -----------------------------------------------------

        for (int i = 0;
             i < ITERATIONS;
             i++) {

            int id =
                    ids.get(
                            i % ids.size()
                    );

            long start =
                    System.nanoTime();

            try {

                executeQuery(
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
    // AGGREGATION BENCHMARK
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

        // Warm-up
        for (int i = 0;
             i < WARMUP;
             i++) {

            try {

                executeQuery(query);

            } catch (Exception ignored) {
            }
        }

        // Measurement
        for (int i = 0;
             i < ITERATIONS;
             i++) {

            long start =
                    System.nanoTime();

            try {

                executeQuery(query);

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
    // EXECUTE QUERY
    // =========================================================

    private void executeQuery(
            String query)
            throws Exception {

        try (Statement stmt =
                     connection.createStatement();
             ResultSet rs =
                     stmt.executeQuery(
                             buildCypherQuery(query)
                     )) {

            while (rs.next()) {
                rs.getString(1);
            }
        }
    }

    /*
     * Converts a normal Cypher query into the PostgreSQL
     * cypher() call required by Apache AGE.
     */
    private String buildCypherQuery(
            String cypher) {

        return
                "SELECT * FROM cypher('" +
                        GRAPH +
                        "', $$" +
                        cypher +
                        "$$) AS (result agtype)";
    }

    // =========================================================
    // MIXED READ / WRITE WORKLOAD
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
                                MIXED_DURATION_SECONDS
                        );

        // -----------------------------------------------------
        // WORKERS
        // -----------------------------------------------------

        for (int worker = 0;
             worker < CONCURRENCY;
             worker++) {

            final int workerId =
                    worker;

            executor.submit(() -> {

                try {

                    startLatch.await();

                    int counter = 0;

                    while (
                            System.nanoTime()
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

                                String query =
                                        String.format(
                                                """
                                                MATCH (u:User {
                                                    user_id: %d
                                                })
                                                RETURN u
                                                """,
                                                userId
                                        );

                                executeQuery(
                                        query
                                );

                            } else {

                                /*
                                 * Temporary write.
                                 * Create and immediately delete.
                                 */

                                int id =
                                        workerId * 100000
                                                + counter;

                                String create =
                                        String.format(
                                                """
                                                CREATE (n:BenchmarkTemp {
                                                    id: %d
                                                })
                                                """,
                                                id
                                        );

                                executeQuery(
                                        create
                                );

                                String delete =
                                        String.format(
                                                """
                                                MATCH (n:BenchmarkTemp {
                                                    id: %d
                                                })
                                                DELETE n
                                                """,
                                                id
                                        );

                                executeQuery(
                                        delete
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
                MIXED_DURATION_SECONDS + 5,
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

        // -----------------------------------------------------
        // OUTPUT
        // -----------------------------------------------------

        System.out.println(
                "Concurrency: "
                        + CONCURRENCY
        );

        System.out.println(
                "Read percentage: "
                        + READ_PERCENT + "%"
        );

        System.out.println(
                "Write percentage: "
                        + WRITE_PERCENT + "%"
        );

        System.out.println(
                "Total operations: "
                        + total
        );

        System.out.println(
                "Successful operations: "
                        + successful.get()
        );

        System.out.println(
                "Failed operations: "
                        + failed.get()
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

        String query =
                "SELECT pg_database_size(current_database())";

        try (Statement stmt =
                     connection.createStatement();
             ResultSet rs =
                     stmt.executeQuery(query)) {

            if (rs.next()) {

                long bytes =
                        rs.getLong(1);

                double sizeMb =
                        bytes /
                                (1024.0 * 1024.0);

                result.setStorageSizeMb(sizeMb);

                System.out.printf(
                        "Storage size: %.2f MB%n",
                        sizeMb
                );
            }
        }

        /*
         * PostgreSQL does not provide a single reliable
         * database-level RAM usage value through this
         * benchmark connection.
         */
        result.setMemoryObservable(false);

        System.out.println(
                "Memory usage: NOT OBSERVABLE"
        );
    }

    // =========================================================
    // PRINT RESULT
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
    // TEST START NODES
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
    // MAIN
    // =========================================================

    public static void main(
            String[] args) {

        ApacheAgeBenchmark benchmark =
                new ApacheAgeBenchmark();

        try {

            benchmark.connect();

            List<Integer> startNodes =
                    generateTestStartNodes();

            System.out.println(
                    "Start nodes: "
                            + startNodes
            );

            // -------------------------------------------------
            // 6 QUERY METRICS
            // -------------------------------------------------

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

            // -------------------------------------------------
            // MIXED WORKLOAD
            // -------------------------------------------------

            benchmark.benchmarkMixedWorkload();

            // -------------------------------------------------
            // FOOTPRINT
            // -------------------------------------------------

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
}
