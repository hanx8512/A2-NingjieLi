import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads and writes a versioned UTF-8 text backup with one record per line.
 * Backups are taken when attraction workers have finished. A malformed record
 * is reported and skipped, so later valid records can still be recovered.
 */
public final class ParkStorage {
    private ParkStorage() { }

    /** Writes the park, reporting success or an I/O failure without crashing. */
    public static boolean save(ThemePark park, File file) {
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), "UTF-8"))) {
            for (String line : snapshot(park)) {
                writer.write(line);
                writer.newLine();
            }
            writer.flush();
            System.out.println("Backup saved: " + file.getPath());
            return true;
        } catch (IOException | SecurityException exception) {
            System.out.println("Backup failed for " + file.getPath() + ": " + exception.getMessage());
            return false;
        }
    }

    /**
     * Loads a fresh park. Missing files or invalid headers return an empty park.
     * A later read failure returns the valid data recovered before that failure.
     */
    public static ThemePark load(File file) {
        ThemePark restored = new ThemePark("Recovered park");
        int skipped = 0;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), "UTF-8"))) {
            String firstLine = reader.readLine();
            String[] header = firstLine == null ? new String[0] : firstLine.split("\\|", -1);
            if (header.length != 3 || !"PARK".equals(header[0]) || !"1".equals(header[1])) {
                System.out.println("Restore failed: missing or unsupported PARK header in " + file);
                return restored;
            }
            try {
                restored = new ThemePark(decode(header[2]));
            } catch (IllegalArgumentException exception) {
                System.out.println("Restore failed: " + exception.getMessage());
                return restored;
            }
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                try {
                    readRecord(restored, line.split("\\|", -1));
                } catch (IllegalArgumentException | IllegalStateException exception) {
                    skipped++;
                    System.out.println("Restore skipped line " + lineNumber + ": "
                            + exception.getMessage());
                }
            }
            System.out.println("Restore completed: " + file.getPath() + "; attractions = "
                    + restored.getAttractionCount() + "; malformed records skipped = " + skipped);
        } catch (IOException | SecurityException exception) {
            System.out.println("Restore could not read " + file.getPath() + ": "
                    + exception.getMessage() + "; keeping valid data already recovered.");
        }
        return restored;
    }

    /**
     * Returns every persisted detail in a stable order for backup and comparison.
     * Text escaping preserves delimiters, percent signs, Unicode and line breaks.
     */
    public static List<String> snapshot(ThemePark park) {
        List<String> lines = new ArrayList<String>();
        lines.add("PARK|1|" + encode(park.getName()));
        for (Attraction attraction : park.getAttractions()) {
            boolean closed = false;
            String result = "";
            if (attraction instanceof Ride) {
                Ride ride = (Ride) attraction;
                closed = ride.isClosedForInspection();
                result = ride.getLastInspectionResult();
            }
            lines.add("ATTRACTION|" + attraction.getType() + "|" + encode(attraction.getId())
                    + "|" + encode(attraction.getName()) + "|" + attraction.getCapacity()
                    + "|" + attraction.getCycleCount() + "|" + closed + "|" + encode(result));
            Staff operator = attraction.getOperator();
            if (operator != null) {
                lines.add("OPERATOR|" + encode(attraction.getId()) + "|" + operator.getId()
                        + "|" + encode(operator.getName()) + "|" + operator.getAge()
                        + "|" + encode(operator.getRole()));
            }
            for (Visitor visitor : attraction.getWaitingVisitors()) {
                lines.add(visitorRecord("QUEUE", attraction, visitor));
            }
            for (Visitor visitor : attraction.getHistory()) {
                lines.add(visitorRecord("HISTORY", attraction, visitor));
            }
        }
        return lines;
    }

    private static String visitorRecord(String type, Attraction attraction, Visitor visitor) {
        return type + "|" + encode(attraction.getId()) + "|" + visitor.getId()
                + "|" + encode(visitor.getName()) + "|" + visitor.getAge()
                + "|" + encode(visitor.getTicketType());
    }

    private static void readRecord(ThemePark park, String[] values) {
        if ("ATTRACTION".equals(values[0])) {
            requireLength(values, 8);
            int capacity = Integer.parseInt(values[4]);
            int cycles = Integer.parseInt(values[5]);
            if (cycles < 0 || !("true".equals(values[6]) || "false".equals(values[6]))) {
                throw new IllegalArgumentException("Invalid cycle count or inspection status.");
            }
            Attraction attraction;
            if ("RIDE".equals(values[1])) {
                Ride ride = new Ride(decode(values[2]), decode(values[3]), capacity);
                ride.restoreInspectionState(Boolean.parseBoolean(values[6]), decode(values[7]));
                attraction = ride;
            } else if ("SHOW".equals(values[1])) {
                if (!"false".equals(values[6]) || !values[7].isEmpty()) {
                    throw new IllegalArgumentException("A show has no inspection state.");
                }
                attraction = new Show(decode(values[2]), decode(values[3]), capacity);
            } else {
                throw new IllegalArgumentException("Unknown attraction type: " + values[1]);
            }
            attraction.restoreCycleCount(cycles);
            if (!park.registerAttraction(attraction)) {
                throw new IllegalArgumentException("Duplicate attraction ID: " + attraction.getId());
            }
        } else if ("OPERATOR".equals(values[0]) || "QUEUE".equals(values[0])
                || "HISTORY".equals(values[0])) {
            requireLength(values, 6);
            Attraction attraction = park.findAttraction(decode(values[1]));
            if (attraction == null) {
                throw new IllegalArgumentException("Unknown attraction ID: " + values[1]);
            }
            int age = Integer.parseInt(values[4]);
            if ("OPERATOR".equals(values[0])) {
                if (attraction.getOperator() != null) {
                    throw new IllegalArgumentException("Duplicate operator record.");
                }
                attraction.assignOperator(new Staff(values[2], decode(values[3]), age,
                        decode(values[5])));
            } else {
                Visitor visitor = new Visitor(values[2], decode(values[3]), age, decode(values[5]));
                if ("QUEUE".equals(values[0])) {
                    attraction.addToQueue(visitor);
                } else {
                    attraction.recordVisit(visitor);
                }
            }
        } else {
            throw new IllegalArgumentException("Unknown record type: " + values[0]);
        }
    }

    private static void requireLength(String[] values, int expected) {
        if (values.length != expected) {
            throw new IllegalArgumentException("Expected " + expected + " fields, found " + values.length);
        }
    }

    private static String encode(String value) {
        return value.replace("%", "%25").replace("|", "%7C")
                .replace("\r", "%0D").replace("\n", "%0A");
    }

    private static String decode(String value) {
        // Decode percent last, so a literal text such as %7C stays literal.
        return value.replace("%7C", "|").replace("%0D", "\r")
                .replace("%0A", "\n").replace("%25", "%");
    }
}
