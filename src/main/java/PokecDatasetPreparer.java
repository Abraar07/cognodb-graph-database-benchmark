import java.io.*;
import java.nio.file.*;
import java.util.*;

public class PokecDatasetPreparer {

    static final int TARGET_EDGES = 150_000;
    static final long SEED = 42;

    public static void main(String[] args) throws Exception {

        Path relationshipsFile = Paths.get(
                "data/raw/soc-pokec-relationships.txt"
        );

        Path profilesFile = Paths.get(
                "data/raw/soc-pokec-profiles.txt"
        );

        Path outputDir = Paths.get("data/benchmark");

        Files.createDirectories(outputDir);

        Path relationshipOutput =
                outputDir.resolve("pokec-150k-relationships.csv");

        Path userOutput =
                outputDir.resolve("pokec-150k-users.csv");

        /*
         * ---------------------------------------------------------
         * 1. Select exactly 150,000 relationships
         * ---------------------------------------------------------
         */

        List<long[]> selectedEdges = new ArrayList<>(TARGET_EDGES);

        Random random = new Random(SEED);

        long totalEdges = 0;

        try (BufferedReader reader =
                     Files.newBufferedReader(relationshipsFile)) {

            String line;

            while ((line = reader.readLine()) != null) {

                line = line.trim();

                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }

                String[] parts = line.split("\\s+");

                if (parts.length < 2) {
                    continue;
                }

                long source = Long.parseLong(parts[0]);
                long target = Long.parseLong(parts[1]);

                totalEdges++;

                long[] edge = {source, target};

                /*
                 * Reservoir sampling.
                 * This gives us a deterministic random sample
                 * of exactly 150,000 edges.
                 */

                if (selectedEdges.size() < TARGET_EDGES) {

                    selectedEdges.add(edge);

                } else {

                    long position =
                            (long) (random.nextDouble() * totalEdges);

                    if (position < TARGET_EDGES) {
                        selectedEdges.set((int) position, edge);
                    }
                }
            }
        }

        System.out.println("Total relationships scanned: "
                + totalEdges);

        System.out.println("Selected relationships: "
                + selectedEdges.size());

        /*
         * ---------------------------------------------------------
         * 2. Collect unique users
         * ---------------------------------------------------------
         */

        Set<Long> userIds = new HashSet<>();

        for (long[] edge : selectedEdges) {

            userIds.add(edge[0]);
            userIds.add(edge[1]);
        }

        System.out.println("Unique users: " + userIds.size());

        /*
         * ---------------------------------------------------------
         * 3. Write relationship CSV
         * ---------------------------------------------------------
         */

        try (BufferedWriter writer =
                     Files.newBufferedWriter(relationshipOutput)) {

            writer.write("source,target");
            writer.newLine();

            for (long[] edge : selectedEdges) {

                writer.write(edge[0] + "," + edge[1]);
                writer.newLine();
            }
        }

        /*
         * ---------------------------------------------------------
         * 4. Scan profile file and extract only required users
         *
         * Columns:
         * 0 = user_id
         * 3 = gender
         * 4 = region
         * 7 = age
         * ---------------------------------------------------------
         */

        int profilesFound = 0;

        try (BufferedReader reader =
                     Files.newBufferedReader(profilesFile);

             BufferedWriter writer =
                     Files.newBufferedWriter(userOutput)) {

            writer.write("user_id,gender,age,region");
            writer.newLine();

            String line;

            while ((line = reader.readLine()) != null) {

                String[] fields = line.split("\\t", -1);

                if (fields.length < 8) {
                    continue;
                }

                long userId;

                try {
                    userId = Long.parseLong(fields[0]);
                } catch (NumberFormatException e) {
                    continue;
                }

                if (!userIds.contains(userId)) {
                    continue;
                }

                String gender = fields[3];
                String region = fields[4];
                String age = fields[7];

                writer.write(
                        userId + "," +
                                csv(gender) + "," +
                                csv(age) + "," +
                                csv(region)
                );

                writer.newLine();

                profilesFound++;
            }
        }

        System.out.println(
                "Profiles extracted: " + profilesFound
        );

        System.out.println();
        System.out.println("Dataset preparation complete!");
        System.out.println(
                "Relationships: " + relationshipOutput
        );
        System.out.println(
                "Users: " + userOutput
        );
    }

    /*
     * Simple CSV escaping
     */
    static String csv(String value) {

        if (value == null) {
            return "";
        }

        value = value.trim();

        if (value.contains(",") ||
                value.contains("\"") ||
                value.contains("\n")) {

            value = value.replace("\"", "\"\"");
            return "\"" + value + "\"";
        }

        return value;
    }
}