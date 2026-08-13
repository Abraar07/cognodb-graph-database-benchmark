package benchmark;

public class BenchmarkConfig {


    // DATASET

    public static final int EXPECTED_USERS = 237653;
    public static final int EXPECTED_RELATIONSHIPS = 150000;

    // LATENCY BENCHMARK

    // Number of executions before measurement.
    // These executions are NOT included in p50/p95.
    public static final int WARMUP_ITERATIONS = 20;

    // Assessment requires at least 100 measured iterations.
    public static final int MEASURED_ITERATIONS = 100;


    // RANDOM START NODES


    // Number of randomly selected users used as traversal
    // starting points.
    public static final int RANDOM_START_NODE_COUNT = 20;

    // Fixed seed makes the benchmark reproducible.
    // All five databases will use the same start nodes.
    public static final long RANDOM_SEED = 12345L;

    // TEST USER

    // Used where a specific user is required for validation
    // or other deterministic tests.
    public static final int TEST_USER_ID = 78849;


    // MIXED WORKLOAD


    // Concurrency levels to test.
    public static final int[] CONCURRENCY_LEVELS = {
            10,
            20,
            40
    };

    // Percentage of operations that are reads.
    public static final int READ_PERCENTAGE = 80;

    // Percentage of operations that are writes.
    public static final int WRITE_PERCENTAGE = 20;

    // Duration of each concurrent workload test.
    public static final int MIXED_WORKLOAD_DURATION_SECONDS = 30;


    // OUTPUT


    public static final String RESULTS_DIRECTORY =
            "benchmark-results";

    public static final String RESULTS_CSV =
            RESULTS_DIRECTORY + "/benchmark-results.csv";

    public static final String REPORT_FILE =
            RESULTS_DIRECTORY + "/benchmark-report.txt";

    // RESOURCE LIMITS


    public static final double CPU_LIMIT_VCPU = 0.5;

    public static final int MEMORY_LIMIT_MB = 512;

    public static final int STORAGE_LIMIT_GB = 1;

    // PRIVATE CONSTRUCTOR


    private BenchmarkConfig() {
        // Prevent object creation.
    }
}