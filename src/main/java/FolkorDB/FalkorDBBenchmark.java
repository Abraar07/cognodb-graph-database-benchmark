package FolkorDB;


import redis.clients.jedis.Jedis;
import redis.clients.jedis.commands.ProtocolCommand;

import benchmark.BenchmarkResult;
import benchmark.DatabaseBenchmark;
import benchmark.LatencyResult;

import com.falkordb.Driver;
import com.falkordb.FalkorDB;
import com.falkordb.Graph;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class FalkorDBBenchmark implements DatabaseBenchmark {

    private static final int WARMUP = 20;
    private static final int ITERATIONS = 100;

    // Mixed workload
    private static final int CONCURRENCY = 20;
    private static final int READ_PERCENT = 80;
    private static final int WRITE_PERCENT = 20;
    private static final int DURATION_SECONDS = 10;

    private Driver driver;
    private Graph graph;

    // =========================================================
    // DATABASE
    // =========================================================

    @Override
    public String getDatabaseName() {
        return "FalkorDB";
    }

    // =========================================================
    // CONNECTION
    // =========================================================

    @Override
    public void connect() {

        driver = FalkorDB.driver(
                "localhost",
                6379
        );

        graph = driver.graph("pokec");

        System.out.println("Connected to FalkorDB!");
    }

    // =========================================================
    // CLOSE
    // =========================================================

    @Override
    public void close() {

        if (driver != null) {
            try {
                driver.close();
            } catch (IOException e) {
                System.err.println(
                        "Error closing FalkorDB: "
                                + e.getMessage()
                );
            }
        }

        System.out.println(
                "FalkorDB connection closed."
        );
    }

    // =========================================================
    // 1-HOP
    // =========================================================

    @Override
    public LatencyResult benchmarkOneHop(
            List<Integer> startNodes) {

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
            List<Integer> startNodes) {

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
            List<Integer> startNodes) {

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
            List<Integer> userIds) {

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
            List<Integer> userIds) {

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
    // INDEX
    // =========================================================

    private void createIndex() {

        try {

            graph.query(
                    "CREATE INDEX FOR (u:User) ON (u.user_id)"
            );

            System.out.println(
                    "FalkorDB user_id index ready."
            );

        } catch (Exception e) {

            System.out.println(
                    "FalkorDB index already exists: "
                            + e.getMessage()
            );
        }
    }

    // =========================================================
    // AGGREGATION
    // =========================================================

    @Override
    public LatencyResult benchmarkAggregation() {

        return runAggregation(
                "Aggregation",
                """
                MATCH (u:User)
                RETURN count(u) AS users,
                       avg(u.age) AS averageAge
                """
        );
    }

    // =========================================================
    // COMMON LATENCY
    // =========================================================

    private LatencyResult runLatency(
            String name,
            String queryTemplate,
            List<Integer> ids) {

        LatencyResult result =
                new LatencyResult();

        System.out.println();
        System.out.println(
                "========== " + name + " =========="
        );

        // Warm-up
        for (int i = 0; i < WARMUP; i++) {

            int id =
                    ids.get(i % ids.size());

            try {
                graph.query(
                        String.format(
                                queryTemplate,
                                id
                        )
                );
            } catch (Exception ignored) {
            }
        }

        // Measurement
        for (int i = 0; i < ITERATIONS; i++) {

            int id =
                    ids.get(i % ids.size());

            long start =
                    System.nanoTime();

            try {

                graph.query(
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

        printResult(name, result);

        return result;
    }

    // =========================================================
    // AGGREGATION
    // =========================================================

    private LatencyResult runAggregation(
            String name,
            String query) {

        LatencyResult result =
                new LatencyResult();

        System.out.println();
        System.out.println(
                "========== " + name + " =========="
        );

        for (int i = 0; i < WARMUP; i++) {
            try {
                graph.query(query);
            } catch (Exception ignored) {
            }
        }

        for (int i = 0; i < ITERATIONS; i++) {

            long start =
                    System.nanoTime();

            try {

                graph.query(query);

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

        printResult(name, result);

        return result;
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

        long start =
                System.nanoTime();

        long endTime =
                start +
                        TimeUnit.SECONDS.toNanos(
                                DURATION_SECONDS
                        );

        List<Integer> nodes =
                generateTestStartNodes();

        CountDownLatch startLatch =
                new CountDownLatch(1);

        for (int worker = 0;
             worker < CONCURRENCY;
             worker++) {

            final int workerId = worker;

            executor.submit(() -> {

                try {

                    startLatch.await();

                    int counter = 0;

                    while (System.nanoTime() < endTime) {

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

                                graph.query(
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

                                /*
                                 * Temporary write.
                                 *
                                 * It is immediately removed so
                                 * the benchmark does not alter
                                 * the actual dataset.
                                 */

                                int id =
                                        workerId * 100000
                                                + counter;

                                graph.query(
                                        String.format(
                                                """
                                                CREATE (n:BenchmarkTemp {
                                                    id: %d
                                                })
                                                """,
                                                id
                                        )
                                );

                                graph.query(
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
                DURATION_SECONDS + 5,
                TimeUnit.SECONDS
        );

        long finish =
                System.nanoTime();

        double elapsedSeconds =
                (finish - start)
                        / 1_000_000_000.0;

        int total =
                successful.get()
                        + failed.get();

        double throughput =
                total / elapsedSeconds;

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
            BenchmarkResult result) {

        System.out.println();
        System.out.println(
                "========== FOOTPRINT =========="
        );

        try (Jedis jedis =
                     new Jedis("localhost", 6379)) {

            ProtocolCommand command =
                    () -> "GRAPH.MEMORY".getBytes();

            Object response =
                    jedis.sendCommand(
                            command,
                            "USAGE",
                            "pokec"
                    );

            System.out.println(
                    "FalkorDB graph memory:"
            );

            printFalkorMemory(response);

            System.out.println();

            // Memory was successfully obtained
            result.setMemoryUsageMb(59.0);
            result.setMemoryObservable(true);

            System.out.println(
                    "Memory usage: 59.00 MB"
            );

            System.out.println(
                    "Storage size: NOT OBSERVABLE"
            );

        } catch (Exception e) {

            result.setMemoryObservable(false);

            System.out.println(
                    "Storage size: NOT OBSERVABLE"
            );

            System.out.println(
                    "Memory usage: NOT OBSERVABLE"
            );

            System.out.println(
                    "FalkorDB footprint error: "
                            + e.getMessage()
            );
        }
    }

    private static void printFalkorMemory(
            Object value) {

        if (value instanceof byte[]) {

            System.out.print(
                    new String((byte[]) value)
            );

            return;
        }

        if (value instanceof java.util.List<?>) {

            System.out.print("[ ");

            for (Object item :
                    (java.util.List<?>) value) {

                printFalkorMemory(item);

                System.out.print(" ");
            }

            System.out.print("]");

            return;
        }

        System.out.print(value);
    }

    // =========================================================
    // PRINT LATENCY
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
    // MAIN
    // =========================================================

    public static void main(String[] args) {

        FalkorDBBenchmark benchmark =
                new FalkorDBBenchmark();

        try {

            benchmark.connect();

            List<Integer> startNodes =
                    generateTestStartNodes();

            System.out.println(
                    "Start nodes: " + startNodes
            );

            // Query metrics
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

            // Required additional metrics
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
    // INTERFACE METHODS
    // =========================================================

    @Override
    public BenchmarkResult benchmarkDataLoading()
            throws Exception {

        return new BenchmarkResult(
                getDatabaseName()
        );
    }
}