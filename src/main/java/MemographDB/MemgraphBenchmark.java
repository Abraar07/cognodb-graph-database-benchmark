package MemographDB;

import benchmark.BenchmarkResult;
import benchmark.DatabaseBenchmark;
import benchmark.LatencyResult;
import org.neo4j.driver.*;

import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class MemgraphBenchmark implements DatabaseBenchmark {

    private static final int WARMUP = 20;
    private static final int ITERATIONS = 100;

    // Mixed workload
    private static final int CONCURRENCY = 20;
    private static final int READ_PERCENT = 80;
    private static final int WRITE_PERCENT = 20;
    private static final int DURATION_SECONDS = 10;

    private Driver driver;

    // =========================================================
    // DATABASE
    // =========================================================

    @Override
    public String getDatabaseName() {
        return "Memgraph";
    }

    // =========================================================
    // CONNECTION
    // =========================================================

    @Override
    public void connect() {

        driver = GraphDatabase.driver(
                "bolt://localhost:7687",
                AuthTokens.basic("", "")
        );

        driver.verifyConnectivity();

        System.out.println(
                "Connected to Memgraph!"
        );
    }

    // =========================================================
    // CLOSE
    // =========================================================

    @Override
    public void close() {

        if (driver != null) {
            driver.close();
        }

        System.out.println(
                "Memgraph connection closed."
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

    private void createIndex() {

        try (Session session = driver.session()) {

            session.run(
                    "CREATE INDEX ON :User(user_id)"
            ).consume();

            System.out.println(
                    "Memgraph user_id index ready."
            );

        } catch (Exception e) {

            System.out.println(
                    "Memgraph index already exists: "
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

            int id = ids.get(i % ids.size());

            try {
                execute(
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

            int id = ids.get(i % ids.size());

            long start = System.nanoTime();

            try {

                execute(
                        String.format(
                                queryTemplate,
                                id
                        )
                );

                long end = System.nanoTime();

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
                execute(query);
            } catch (Exception ignored) {
            }
        }

        for (int i = 0; i < ITERATIONS; i++) {

            long start = System.nanoTime();

            try {

                execute(query);

                long end = System.nanoTime();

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
    // EXECUTE QUERY
    // =========================================================

    private void execute(String query) {

        try (Session session = driver.session()) {
            session.run(query).consume();
        }
    }

    // =========================================================
    // MIXED READ / WRITE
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

        long startTime =
                System.nanoTime();

        long endTime =
                startTime +
                        TimeUnit.SECONDS.toNanos(
                                DURATION_SECONDS
                        );

        List<Integer> nodes =
                generateTestStartNodes();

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

                                execute(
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
                                        workerId * 100000
                                                + counter;

                                execute(
                                        String.format(
                                                """
                                                CREATE (n:BenchmarkTemp {
                                                    id: %d
                                                })
                                                """,
                                                id
                                        )
                                );

                                execute(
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

        double elapsed =
                (System.nanoTime() - startTime)
                        / 1_000_000_000.0;

        int total =
                successful.get()
                        + failed.get();

        double throughput =
                total / elapsed;

        System.out.println(
                "Concurrency: " + CONCURRENCY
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
                "Total operations: " + total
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
            BenchmarkResult result) throws Exception {

        System.out.println();
        System.out.println(
                "========== FOOTPRINT =========="
        );

        String query = "SHOW STORAGE INFO";

        try (Session session = driver.session()) {

            Result queryResult = session.run(query);

            if (!queryResult.hasNext()) {
                System.out.println(
                        "Storage info not available"
                );
                return;
            }

            org.neo4j.driver.Record record =
                    queryResult.next();

            // -----------------------------
            // Disk
            // -----------------------------

            Value diskValue =
                    record.get("disk_usage");

            if (!diskValue.isNull()) {

                double diskMb =
                        diskValue.asLong()
                                / (1024.0 * 1024.0);

                result.setStorageSizeMb(
                        diskMb
                );

                System.out.printf(
                        "Storage size: %.2f MB%n",
                        diskMb
                );

            } else {

                System.out.println(
                        "Storage size: NOT OBSERVABLE"
                );
            }

            // -----------------------------
            // Memory
            // -----------------------------

            Value memoryValue =
                    record.get("memory_usage");

            if (!memoryValue.isNull()) {

                double memoryMb =
                        memoryValue.asLong()
                                / (1024.0 * 1024.0);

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
    // MAIN
    // =========================================================

    public static void main(String[] args) {

        MemgraphBenchmark benchmark =
                new MemgraphBenchmark();

        try {

            benchmark.connect();

            List<Integer> startNodes =
                    generateTestStartNodes();

            System.out.println(
                    "Start nodes: " + startNodes
            );

            benchmark.benchmarkOneHop(startNodes);
            benchmark.benchmarkTwoHop(startNodes);
            benchmark.benchmarkThreeHop(startNodes);
            benchmark.benchmarkPointLookup(startNodes);
            benchmark.benchmarkIndexedLookup(startNodes);
            benchmark.benchmarkAggregation();

            // Required metrics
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