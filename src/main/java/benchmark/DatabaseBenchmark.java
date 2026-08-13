package benchmark;

import java.util.List;

public interface DatabaseBenchmark {

    // =========================================================
    // DATABASE INFORMATION
    // =========================================================

    String getDatabaseName();


    // =========================================================
    // CONNECTION
    // =========================================================

    void connect() throws Exception;

    void close();


    // =========================================================
    // DATA LOADING
    // =========================================================

    BenchmarkResult benchmarkDataLoading() throws Exception;


    // =========================================================
    // LATENCY WORKLOADS
    // =========================================================

    LatencyResult benchmarkOneHop(
            List<Integer> startNodes
    ) throws Exception;

    LatencyResult benchmarkTwoHop(
            List<Integer> startNodes
    ) throws Exception;

    LatencyResult benchmarkThreeHop(
            List<Integer> startNodes
    ) throws Exception;


    // =========================================================
    // LOOKUPS
    // =========================================================

    LatencyResult benchmarkPointLookup(
            List<Integer> userIds
    ) throws Exception;

    LatencyResult benchmarkIndexedLookup(
            List<Integer> userIds
    ) throws Exception;


    // =========================================================
    // AGGREGATION
    // =========================================================

    LatencyResult benchmarkAggregation()
            throws Exception;


    // =========================================================
    // MIXED READ / WRITE WORKLOAD
    // =========================================================

    BenchmarkResult benchmarkMixedWorkload()
            throws Exception;


    // =========================================================
    // FOOTPRINT
    // =========================================================

    void collectFootprint(
            BenchmarkResult result
    ) throws Exception;
}