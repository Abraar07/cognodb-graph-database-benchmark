package benchmark;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LatencyResult {

    private final List<Double> latenciesMs = new ArrayList<>();

    private int successfulExecutions = 0;
    private int failedExecutions = 0;

    // Add a successful execution time
    public void addLatency(double latencyMs) {
        latenciesMs.add(latencyMs);
        successfulExecutions++;
    }

    // Record a failed execution
    public void recordFailure() {
        failedExecutions++;
    }

    public int getSuccessfulExecutions() {
        return successfulExecutions;
    }

    public int getFailedExecutions() {
        return failedExecutions;
    }

    public int getTotalExecutions() {
        return successfulExecutions + failedExecutions;
    }

    public double getMin() {

        if (latenciesMs.isEmpty()) {
            return Double.NaN;
        }

        return Collections.min(latenciesMs);
    }

    public double getMax() {

        if (latenciesMs.isEmpty()) {
            return Double.NaN;
        }

        return Collections.max(latenciesMs);
    }

    public double getAverage() {

        if (latenciesMs.isEmpty()) {
            return Double.NaN;
        }

        double sum = 0;

        for (double latency : latenciesMs) {
            sum += latency;
        }

        return sum / latenciesMs.size();
    }

    public double getP50() {

        return getPercentile(50);
    }

    public double getP95() {

        return getPercentile(95);
    }

    private double getPercentile(double percentile) {

        if (latenciesMs.isEmpty()) {
            return Double.NaN;
        }

        List<Double> sorted =
                new ArrayList<>(latenciesMs);

        Collections.sort(sorted);

        double position =
                (percentile / 100.0)
                        * (sorted.size() - 1);

        int lower = (int) Math.floor(position);
        int upper = (int) Math.ceil(position);

        if (lower == upper) {
            return sorted.get(lower);
        }

        double weight = position - lower;

        return sorted.get(lower)
                + weight
                * (sorted.get(upper)
                - sorted.get(lower));
    }
}