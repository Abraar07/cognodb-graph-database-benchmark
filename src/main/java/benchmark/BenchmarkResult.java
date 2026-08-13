package benchmark;

import java.util.ArrayList;
import java.util.List;

public class BenchmarkResult {

    private final String databaseName;

    // =========================================================
    // DATA LOADING
    // =========================================================

    private int usersLoaded;
    private int relationshipsLoaded;

    private double userLoadTimeSeconds;
    private double relationshipLoadTimeSeconds;
    private double totalLoadTimeSeconds;

    // =========================================================
    // QUERY LATENCY RESULTS
    // =========================================================

    private LatencyResult oneHopResult;
    private LatencyResult twoHopResult;
    private LatencyResult threeHopResult;

    private LatencyResult pointLookupResult;
    private LatencyResult indexedLookupResult;
    private LatencyResult aggregationResult;

    // =========================================================
    // MIXED WORKLOAD
    // =========================================================

    private double mixedWorkloadThroughput;

    private int mixedWorkloadConcurrency;

    private int mixedWorkloadSuccessful;
    private int mixedWorkloadFailed;

    private int readPercentage;
    private int writePercentage;

    // =========================================================
    // FOOTPRINT
    // =========================================================

    private double storageSizeMb;

    private double memoryUsageMb;

    private boolean memoryObservable;

    // =========================================================
    // ERRORS / CAVEATS
    // =========================================================

    private final List<BenchmarkError> errors =
            new ArrayList<>();


    // =========================================================
    // CONSTRUCTOR
    // =========================================================

    public BenchmarkResult(String databaseName) {
        this.databaseName = databaseName;
    }


    // =========================================================
    // DATABASE
    // =========================================================

    public String getDatabaseName() {
        return databaseName;
    }


    // =========================================================
    // DATA LOADING
    // =========================================================

    public int getUsersLoaded() {
        return usersLoaded;
    }

    public void setUsersLoaded(int usersLoaded) {
        this.usersLoaded = usersLoaded;
    }

    public int getRelationshipsLoaded() {
        return relationshipsLoaded;
    }

    public void setRelationshipsLoaded(int relationshipsLoaded) {
        this.relationshipsLoaded = relationshipsLoaded;
    }

    public double getUserLoadTimeSeconds() {
        return userLoadTimeSeconds;
    }

    public void setUserLoadTimeSeconds(
            double userLoadTimeSeconds) {

        this.userLoadTimeSeconds = userLoadTimeSeconds;
    }

    public double getRelationshipLoadTimeSeconds() {
        return relationshipLoadTimeSeconds;
    }

    public void setRelationshipLoadTimeSeconds(
            double relationshipLoadTimeSeconds) {

        this.relationshipLoadTimeSeconds =
                relationshipLoadTimeSeconds;
    }

    public double getTotalLoadTimeSeconds() {
        return totalLoadTimeSeconds;
    }

    public void setTotalLoadTimeSeconds(
            double totalLoadTimeSeconds) {

        this.totalLoadTimeSeconds =
                totalLoadTimeSeconds;
    }


    // =========================================================
    // QUERY RESULTS
    // =========================================================

    public LatencyResult getOneHopResult() {
        return oneHopResult;
    }

    public void setOneHopResult(
            LatencyResult oneHopResult) {

        this.oneHopResult = oneHopResult;
    }

    public LatencyResult getTwoHopResult() {
        return twoHopResult;
    }

    public void setTwoHopResult(
            LatencyResult twoHopResult) {

        this.twoHopResult = twoHopResult;
    }

    public LatencyResult getThreeHopResult() {
        return threeHopResult;
    }

    public void setThreeHopResult(
            LatencyResult threeHopResult) {

        this.threeHopResult = threeHopResult;
    }

    public LatencyResult getPointLookupResult() {
        return pointLookupResult;
    }

    public void setPointLookupResult(
            LatencyResult pointLookupResult) {

        this.pointLookupResult = pointLookupResult;
    }

    public LatencyResult getIndexedLookupResult() {
        return indexedLookupResult;
    }

    public void setIndexedLookupResult(
            LatencyResult indexedLookupResult) {

        this.indexedLookupResult = indexedLookupResult;
    }

    public LatencyResult getAggregationResult() {
        return aggregationResult;
    }

    public void setAggregationResult(
            LatencyResult aggregationResult) {

        this.aggregationResult = aggregationResult;
    }


    // =========================================================
    // MIXED WORKLOAD
    // =========================================================

    public double getMixedWorkloadThroughput() {
        return mixedWorkloadThroughput;
    }

    public void setMixedWorkloadThroughput(
            double mixedWorkloadThroughput) {

        this.mixedWorkloadThroughput =
                mixedWorkloadThroughput;
    }

    public int getMixedWorkloadConcurrency() {
        return mixedWorkloadConcurrency;
    }

    public void setMixedWorkloadConcurrency(
            int mixedWorkloadConcurrency) {

        this.mixedWorkloadConcurrency =
                mixedWorkloadConcurrency;
    }

    public int getMixedWorkloadSuccessful() {
        return mixedWorkloadSuccessful;
    }

    public void setMixedWorkloadSuccessful(
            int mixedWorkloadSuccessful) {

        this.mixedWorkloadSuccessful =
                mixedWorkloadSuccessful;
    }

    public int getMixedWorkloadFailed() {
        return mixedWorkloadFailed;
    }

    public void setMixedWorkloadFailed(
            int mixedWorkloadFailed) {

        this.mixedWorkloadFailed =
                mixedWorkloadFailed;
    }

    public int getReadPercentage() {
        return readPercentage;
    }

    public void setReadPercentage(
            int readPercentage) {

        this.readPercentage = readPercentage;
    }

    public int getWritePercentage() {
        return writePercentage;
    }

    public void setWritePercentage(
            int writePercentage) {

        this.writePercentage = writePercentage;
    }


    // =========================================================
    // FOOTPRINT
    // =========================================================

    public double getStorageSizeMb() {
        return storageSizeMb;
    }

    public void setStorageSizeMb(
            double storageSizeMb) {

        this.storageSizeMb = storageSizeMb;
    }

    public double getMemoryUsageMb() {
        return memoryUsageMb;
    }

    public void setMemoryUsageMb(
            double memoryUsageMb) {

        this.memoryUsageMb = memoryUsageMb;
    }

    public boolean isMemoryObservable() {
        return memoryObservable;
    }

    public void setMemoryObservable(
            boolean memoryObservable) {

        this.memoryObservable = memoryObservable;
    }


    // =========================================================
    // ERRORS / CAVEATS
    // =========================================================

    public void addError(BenchmarkError error) {
        errors.add(error);
    }

    public List<BenchmarkError> getErrors() {
        return errors;
    }
}