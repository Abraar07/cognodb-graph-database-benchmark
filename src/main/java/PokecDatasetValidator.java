import java.io.*;
import java.nio.file.*;
import java.util.*;

public class PokecDatasetValidator {

    public static void main(String[] args) throws Exception {

        Path usersFile = Paths.get(
                "data/benchmark/pokec-150k-users.csv"
        );

        Path relationshipsFile = Paths.get(
                "data/benchmark/pokec-150k-relationships.csv"
        );

        Set<Long> userIds = new HashSet<>();

        // -----------------------------
        // Validate users CSV
        // -----------------------------
        int userRows = 0;
        boolean usersValid = true;

        try (BufferedReader reader =
                     Files.newBufferedReader(usersFile)) {

            String header = reader.readLine();

            if (!"user_id,gender,age,region".equals(header)) {
                System.out.println("❌ Invalid users header");
                usersValid = false;
            }

            String line;

            while ((line = reader.readLine()) != null) {

                if (line.isBlank()) {
                    continue;
                }

                String[] parts = line.split(",", 4);

                if (parts.length != 4) {
                    System.out.println(
                            "❌ Malformed user row: " + line
                    );
                    usersValid = false;
                    continue;
                }

                try {
                    long userId = Long.parseLong(parts[0]);
                    if (!parts[1].equals("null")) {
                        Integer.parseInt(parts[1]);
                    }

                    if (!parts[2].equals("null")) {
                        Integer.parseInt(parts[2]);
                    }

                    userIds.add(userId);
                    userRows++;

                } catch (NumberFormatException e) {
                    System.out.println(
                            "❌ Invalid user data: " + line
                    );
                    usersValid = false;
                }
            }
        }

        // -----------------------------
        // Validate relationships CSV
        // -----------------------------
        int relationshipRows = 0;
        boolean relationshipsValid = true;

        Set<String> relationships = new HashSet<>();

        try (BufferedReader reader =
                     Files.newBufferedReader(relationshipsFile)) {

            String header = reader.readLine();

            if (!"source,target".equals(header)) {
                System.out.println(
                        "❌ Invalid relationships header"
                );
                relationshipsValid = false;
            }

            String line;

            while ((line = reader.readLine()) != null) {

                if (line.isBlank()) {
                    continue;
                }

                String[] parts = line.split(",");

                if (parts.length != 2) {
                    System.out.println(
                            "❌ Malformed relationship: " + line
                    );
                    relationshipsValid = false;
                    continue;
                }

                try {

                    long source = Long.parseLong(parts[0]);
                    long target = Long.parseLong(parts[1]);

                    // Verify both users exist
                    if (!userIds.contains(source)) {
                        System.out.println(
                                "❌ Source user missing: " + source
                        );
                        relationshipsValid = false;
                    }

                    if (!userIds.contains(target)) {
                        System.out.println(
                                "❌ Target user missing: " + target
                        );
                        relationshipsValid = false;
                    }

                    // Check duplicate relationship
                    String edge = source + "->" + target;

                    if (!relationships.add(edge)) {
                        System.out.println(
                                "⚠️ Duplicate relationship: " + edge
                        );
                    }

                    relationshipRows++;

                } catch (NumberFormatException e) {

                    System.out.println(
                            "❌ Invalid relationship: " + line
                    );

                    relationshipsValid = false;
                }
            }
        }

        // -----------------------------
        // Final results
        // -----------------------------

        System.out.println();
        System.out.println("========== VALIDATION ==========");

        System.out.println(
                "Users: " + userRows
        );

        System.out.println(
                "Unique users: " + userIds.size()
        );

        System.out.println(
                "Relationships: " + relationshipRows
        );

        System.out.println(
                "Unique relationships: " + relationships.size()
        );

        System.out.println(
                "Users CSV valid: " + usersValid
        );

        System.out.println(
                "Relationships CSV valid: "
                        + relationshipsValid
        );

        if (userRows == 237653 &&
                userIds.size() == 237653 &&
                relationshipRows == 150000 &&
                relationships.size() == 150000 &&
                usersValid &&
                relationshipsValid) {

            System.out.println();
            System.out.println(
                    "✅ DATASET VALIDATION PASSED"
            );

        } else {

            System.out.println();
            System.out.println(
                    "❌ DATASET VALIDATION FAILED"
            );
        }
    }
}