package benchmark;

import ApacheDB.ApacheAgeBenchmark;
import ArcadeDB.ArcadeDBBenchmark;
import CongoDB.CognoDBBenchmark;
import FolkorDB.FalkorDBBenchmark;
import MemographDB.MemgraphBenchmark;

import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BenchmarkRunner {

    private static final List<Integer> START_NODES = List.of(
            78849, 11226, 78414, 818073, 475717,
            919781, 1065815, 569862, 371311, 405395
    );

    private static final List<BenchmarkResult> RESULTS =
            new ArrayList<>();

    public static void main(String[] args) {

        System.out.println();
        System.out.println("==============================================================");
        System.out.println("                 GRAPH DATABASE BENCHMARK");
        System.out.println("==============================================================");

        runDatabase(new ApacheAgeBenchmark());
        runDatabase(new CognoDBBenchmark());
        runDatabase(new MemgraphBenchmark());
        runDatabase(new FalkorDBBenchmark());
        runDatabase(new ArcadeDBBenchmark());

        printFinalComparison();

        try {
            writeCsv();
            writeTxt();
            System.out.println();
            System.out.println("Created: benchmark_results.csv");
            System.out.println("Created: benchmark_results.txt");
        } catch (Exception e) {
            System.out.println("Could not write result files:");
            e.printStackTrace();
        }

        System.out.println();
        System.out.println("==============================================================");
        System.out.println("                    BENCHMARK COMPLETE");
        System.out.println("==============================================================");
    }

    private static void runDatabase(DatabaseBenchmark db) {

        System.out.println();
        System.out.println("##############################################################");
        System.out.println("DATABASE: " + db.getDatabaseName());
        System.out.println("##############################################################");

        BenchmarkResult result =
                new BenchmarkResult(db.getDatabaseName());

        try {
            db.connect();

            System.out.println("Start nodes: " + START_NODES);

            result.setOneHopResult(
                    db.benchmarkOneHop(START_NODES)
            );

            result.setTwoHopResult(
                    db.benchmarkTwoHop(START_NODES)
            );

            result.setThreeHopResult(
                    db.benchmarkThreeHop(START_NODES)
            );

            result.setPointLookupResult(
                    db.benchmarkPointLookup(START_NODES)
            );

            result.setIndexedLookupResult(
                    db.benchmarkIndexedLookup(START_NODES)
            );

            result.setAggregationResult(
                    db.benchmarkAggregation()
            );

            BenchmarkResult mixed =
                    db.benchmarkMixedWorkload();

            copyMixedResults(mixed, result);

            db.collectFootprint(result);

        } catch (Exception e) {
            System.out.println();
            System.out.println(
                    "Benchmark failed for " +
                            db.getDatabaseName()
            );
            e.printStackTrace();

        } finally {
            try {
                db.close();
            } catch (Exception e) {
                System.out.println(
                        "Error closing " +
                                db.getDatabaseName()
                );
            }
        }

        RESULTS.add(result);
        printDatabaseSummary(result);
    }

    private static void copyMixedResults(
            BenchmarkResult source,
            BenchmarkResult target) {

        if (source == null) {
            return;
        }

        target.setMixedWorkloadThroughput(
                source.getMixedWorkloadThroughput()
        );

        target.setMixedWorkloadConcurrency(
                source.getMixedWorkloadConcurrency()
        );

        target.setMixedWorkloadSuccessful(
                source.getMixedWorkloadSuccessful()
        );

        target.setMixedWorkloadFailed(
                source.getMixedWorkloadFailed()
        );

        target.setReadPercentage(
                source.getReadPercentage()
        );

        target.setWritePercentage(
                source.getWritePercentage()
        );
    }

    private static void printDatabaseSummary(
            BenchmarkResult r) {

        System.out.println();
        System.out.println(
                "================ " +
                        r.getDatabaseName() +
                        " SUMMARY ================"
        );

        printLatency("1-Hop", r.getOneHopResult());
        printLatency("2-Hop", r.getTwoHopResult());
        printLatency("3-Hop", r.getThreeHopResult());
        printLatency("Point Lookup", r.getPointLookupResult());
        printLatency("Indexed Lookup", r.getIndexedLookupResult());
        printLatency("Aggregation", r.getAggregationResult());

        System.out.printf(
                Locale.US,
                "Mixed Workload -> %.2f ops/sec | " +
                        "Concurrency: %d | Read: %d%% | Write: %d%% | " +
                        "Success: %d | Failed: %d%n",
                r.getMixedWorkloadThroughput(),
                r.getMixedWorkloadConcurrency(),
                r.getReadPercentage(),
                r.getWritePercentage(),
                r.getMixedWorkloadSuccessful(),
                r.getMixedWorkloadFailed()
        );

        System.out.printf(
                Locale.US,
                "Footprint -> Storage: %s | Memory: %s%n",
                storage(r),
                memory(r)
        );

        System.out.println(
                "=============================================================="
        );
    }

    private static void printLatency(
            String name,
            LatencyResult r) {

        if (r == null || r.getSuccessfulExecutions() == 0) {
            System.out.println(
                    name + " -> FAILED / NO VALID RESULT"
            );
            return;
        }

        System.out.printf(
                Locale.US,
                "%s -> P50: %.3f ms | P95: %.3f ms | Avg: %.3f ms | " +
                        "Success: %d | Failed: %d%n",
                name,
                r.getP50(),
                r.getP95(),
                r.getAverage(),
                r.getSuccessfulExecutions(),
                r.getFailedExecutions()
        );
    }

    // ============================================================
    // FINAL 8-METRIC COMPARISON
    // ============================================================

    private static void printFinalComparison() {

        System.out.println();
        System.out.println();
        System.out.println(
                "================================================================================================================================"
        );
        System.out.println(
                "                         FINAL COMPARISON - 8 METRICS"
        );
        System.out.println(
                "================================================================================================================================"
        );

        System.out.printf(
                "%-14s %-18s %-18s %-18s %-18s %-18s %-18s %-20s %-22s%n",
                "Database",
                "1-Hop P50/P95",
                "2-Hop P50/P95",
                "3-Hop P50/P95",
                "Point P50/P95",
                "Index P50/P95",
                "Agg P50/P95",
                "Mixed ops/sec",
                "Footprint"
        );

        System.out.println(
                "--------------------------------------------------------------------------------------------------------------------------------"
        );

        for (BenchmarkResult r : RESULTS) {

            System.out.printf(
                    Locale.US,
                    "%-14s %-18s %-18s %-18s %-18s %-18s %-18s %-20s %-22s%n",
                    shortName(r.getDatabaseName()),
                    latencyCell(r.getOneHopResult()),
                    latencyCell(r.getTwoHopResult()),
                    latencyCell(r.getThreeHopResult()),
                    latencyCell(r.getPointLookupResult()),
                    latencyCell(r.getIndexedLookupResult()),
                    latencyCell(r.getAggregationResult()),
                    String.format(
                            Locale.US,
                            "%.2f",
                            r.getMixedWorkloadThroughput()
                    ),
                    storage(r) + " / " + memory(r)
            );
        }

        System.out.println(
                "================================================================================================================================"
        );

        System.out.println();
        System.out.println(
                "Latency columns = P50/P95 in milliseconds."
        );
        System.out.println(
                "Mixed workload = ops/sec at stated concurrency and read/write mix."
        );
        System.out.println(
                "Footprint = Storage / Memory."
        );
        System.out.println(
                "N/A = metric not observable; FAILED = benchmark produced no valid result."
        );
    }

    private static String latencyCell(
            LatencyResult r) {

        if (r == null || r.getSuccessfulExecutions() == 0) {
            return "FAILED";
        }

        return String.format(
                Locale.US,
                "%.2f/%.2f",
                r.getP50(),
                r.getP95()
        );
    }

    private static String shortName(
            String name) {

        if (name == null) {
            return "Unknown";
        }

        return name
                .replace("Apache ", "")
                .replace("CognoDB", "CognoDB")
                .replace("Memgraph", "Memgraph")
                .replace("FalkorDB", "FalkorDB")
                .replace("ArcadeDB", "ArcadeDB");
    }

    private static String storage(
            BenchmarkResult r) {

        if (r.getStorageSizeMb() <= 0) {
            return "N/A";
        }

        return String.format(
                Locale.US,
                "%.2f MB",
                r.getStorageSizeMb()
        );
    }

    private static String memory(
            BenchmarkResult r) {

        if (!r.isMemoryObservable() ||
                r.getMemoryUsageMb() <= 0) {
            return "N/A";
        }

        return String.format(
                Locale.US,
                "%.2f MB",
                r.getMemoryUsageMb()
        );
    }

    // ============================================================
    // CSV
    // ============================================================

    private static void writeCsv()
            throws Exception {

        try (PrintWriter out =
                     new PrintWriter(
                             new FileWriter(
                                     "benchmark_results.csv"
                             ))) {

            out.println(
                    "Database," +
                            "1-Hop P50 (ms),1-Hop P95 (ms)," +
                            "2-Hop P50 (ms),2-Hop P95 (ms)," +
                            "3-Hop P50 (ms),3-Hop P95 (ms)," +
                            "Point P50 (ms),Point P95 (ms)," +
                            "Indexed P50 (ms),Indexed P95 (ms)," +
                            "Aggregation P50 (ms),Aggregation P95 (ms)," +
                            "Mixed Throughput (ops/sec)," +
                            "Concurrency,Read %,Write %," +
                            "Mixed Success,Mixed Failed," +
                            "Storage (MB),Memory (MB)"
            );

            for (BenchmarkResult r : RESULTS) {

                out.println(
                        csv(r.getDatabaseName()) + "," +
                                csvLatency(r.getOneHopResult()) + "," +
                                csvLatency(r.getTwoHopResult()) + "," +
                                csvLatency(r.getThreeHopResult()) + "," +
                                csvLatency(r.getPointLookupResult()) + "," +
                                csvLatency(r.getIndexedLookupResult()) + "," +
                                csvLatency(r.getAggregationResult()) + "," +
                                number(r.getMixedWorkloadThroughput()) + "," +
                                r.getMixedWorkloadConcurrency() + "," +
                                r.getReadPercentage() + "," +
                                r.getWritePercentage() + "," +
                                r.getMixedWorkloadSuccessful() + "," +
                                r.getMixedWorkloadFailed() + "," +
                                storageCsv(r) + "," +
                                memoryCsv(r)
                );
            }
        }
    }

    private static String csvLatency(
            LatencyResult r) {

        if (r == null ||
                r.getSuccessfulExecutions() == 0) {
            return "FAILED,FAILED";
        }

        return String.format(
                Locale.US,
                "%.3f,%.3f",
                r.getP50(),
                r.getP95()
        );
    }

    private static String number(
            double value) {

        return String.format(
                Locale.US,
                "%.3f",
                value
        );
    }

    private static String storageCsv(
            BenchmarkResult r) {

        if (r.getStorageSizeMb() <= 0) {
            return "N/A";
        }

        return String.format(
                Locale.US,
                "%.3f",
                r.getStorageSizeMb()
        );
    }

    private static String memoryCsv(
            BenchmarkResult r) {

        if (!r.isMemoryObservable() ||
                r.getMemoryUsageMb() <= 0) {
            return "N/A";
        }

        return String.format(
                Locale.US,
                "%.3f",
                r.getMemoryUsageMb()
        );
    }

    private static String csv(
            String value) {

        if (value == null) {
            return "";
        }

        return "\"" +
                value.replace("\"", "\"\"") +
                "\"";
    }

    // ============================================================
    // TXT REPORT
    // ============================================================

    private static void writeTxt()
            throws Exception {

        try (PrintWriter out =
                     new PrintWriter(
                             new FileWriter(
                                     "benchmark_results.txt"
                             ))) {

            out.println(
                    "GRAPH DATABASE BENCHMARK RESULTS"
            );

            out.println(
                    "================================"
            );

            out.println();

            for (BenchmarkResult r : RESULTS) {

                out.println(
                        "DATABASE: " +
                                r.getDatabaseName()
                );

                out.println(
                        "--------------------------------"
                );

                writeLatencyTxt(
                        out,
                        "1-Hop",
                        r.getOneHopResult()
                );

                writeLatencyTxt(
                        out,
                        "2-Hop",
                        r.getTwoHopResult()
                );

                writeLatencyTxt(
                        out,
                        "3-Hop",
                        r.getThreeHopResult()
                );

                writeLatencyTxt(
                        out,
                        "Point Lookup",
                        r.getPointLookupResult()
                );

                writeLatencyTxt(
                        out,
                        "Indexed Lookup",
                        r.getIndexedLookupResult()
                );

                writeLatencyTxt(
                        out,
                        "Aggregation",
                        r.getAggregationResult()
                );

                out.printf(
                        Locale.US,
                        "Mixed Workload: %.2f ops/sec | " +
                                "Concurrency: %d | Read: %d%% | Write: %d%% | " +
                                "Success: %d | Failed: %d%n",
                        r.getMixedWorkloadThroughput(),
                        r.getMixedWorkloadConcurrency(),
                        r.getReadPercentage(),
                        r.getWritePercentage(),
                        r.getMixedWorkloadSuccessful(),
                        r.getMixedWorkloadFailed()
                );

                out.println(
                        "Footprint: Storage = " +
                                storage(r) +
                                " | Memory = " +
                                memory(r)
                );

                out.println();
            }

            out.println();
            out.println(
                    "FINAL COMPARISON - 8 METRICS"
            );
            out.println(
                    "============================"
            );
            out.println();

            out.printf(
                    "%-14s %-18s %-18s %-18s %-18s %-18s %-18s %-20s %-22s%n",
                    "Database",
                    "1-Hop P50/P95",
                    "2-Hop P50/P95",
                    "3-Hop P50/P95",
                    "Point P50/P95",
                    "Index P50/P95",
                    "Agg P50/P95",
                    "Mixed ops/sec",
                    "Storage / Memory"
            );

            out.println(
                    "--------------------------------------------------------------------------------------------------------------------------------"
            );

            for (BenchmarkResult r : RESULTS) {

                out.printf(
                        Locale.US,
                        "%-14s %-18s %-18s %-18s %-18s %-18s %-18s %-20s %-22s%n",
                        shortName(r.getDatabaseName()),
                        latencyCell(r.getOneHopResult()),
                        latencyCell(r.getTwoHopResult()),
                        latencyCell(r.getThreeHopResult()),
                        latencyCell(r.getPointLookupResult()),
                        latencyCell(r.getIndexedLookupResult()),
                        latencyCell(r.getAggregationResult()),
                        String.format(
                                Locale.US,
                                "%.2f",
                                r.getMixedWorkloadThroughput()
                        ),
                        storage(r) +
                                " / " +
                                memory(r)
                );
            }

            out.println();
            out.println(
                    "Latency values are P50/P95 in milliseconds."
            );

            out.println(
                    "Mixed workload uses the stated concurrency and read/write mix."
            );

            out.println(
                    "N/A means the resource metric was not observable."
            );

            out.println(
                    "FAILED means the benchmark did not produce a valid result."
            );
        }
    }

    private static void writeLatencyTxt(
            PrintWriter out,
            String name,
            LatencyResult r) {

        if (r == null ||
                r.getSuccessfulExecutions() == 0) {

            out.println(
                    name +
                            ": FAILED / NO VALID RESULT"
            );

            return;
        }

        out.printf(
                Locale.US,
                "%s: P50 = %.3f ms | P95 = %.3f ms | Avg = %.3f ms | " +
                        "Success = %d | Failed = %d%n",
                name,
                r.getP50(),
                r.getP95(),
                r.getAverage(),
                r.getSuccessfulExecutions(),
                r.getFailedExecutions()
        );
    }
}
