package benchmark;

public class BenchmarkError {

    private final String database;
    private final String category;
    private final String metric;
    private final String errorType;
    private final String message;

    public BenchmarkError(
            String database,
            String category,
            String metric,
            String errorType,
            String message
    ) {
        this.database = database;
        this.category = category;
        this.metric = metric;
        this.errorType = errorType;
        this.message = message;
    }

    public String getDatabase() {
        return database;
    }

    public String getCategory() {
        return category;
    }

    public String getMetric() {
        return metric;
    }

    public String getErrorType() {
        return errorType;
    }

    public String getMessage() {
        return message;
    }

    @Override
    public String toString() {

        return "Database: " + database +
                " | Category: " + category +
                " | Metric: " + metric +
                " | Type: " + errorType +
                " | Message: " + message;
    }
}