import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Scripted, console-based demonstrations of all eight assessment parts. */
public final class AssignmentTwo {
    private static int checks;

    private AssignmentTwo() { }

    /** Runs eight independent demonstrations; each creates its own objects. */
    public static void main(String[] args) throws IOException {
        // Part 1: Model staff and visitors, then demonstrate age ordering.
        demonstratePeople();

        // Part 2: Model rides, shows and inspectable toilet facilities.
        demonstrateAttractions();

        // Part 3: Add, display and remove visitors in FIFO order.
        demonstrateWaitingLine();

        // Part 4: Record, search, count and sort visit history.
        demonstrateHistory();

        // Part 5: Run successful cycles and demonstrate refusal conditions.
        demonstrateCycles();

        // Part 6: Register attractions and distinguish admissions from people.
        demonstrateParkManagement();

        // Part 7: Back up, restore and recover valid records from damaged files.
        demonstrateStorage();

        // Part 8: Run attractions concurrently and wait for the final total.
        demonstrateConcurrency();

        System.out.println("\nAll eight parts completed. Demonstration checks passed: " + checks);
    }

    private static void demonstratePeople() {
        heading(1, "Modelling the park's people");
        Staff operator = new Staff("101", "Jordan Lee", 28);
        Staff inspector = new Staff("102", "Morgan Chen", 41, "Safety inspector");
        System.out.println(operator);
        System.out.println(inspector);
        List<Visitor> visitors = sampleVisitors();
        System.out.println("Visitors before age ordering: " + visitors);
        Collections.sort(visitors);
        System.out.println("Visitors after age ordering: " + visitors);
        check(visitors.get(0).getAge() == 17 && visitors.get(2).getAge() == 30,
                "natural order is ascending age");
        Visitor copy = new Visitor("201", "Alex", 21, "Standard");
        check(copy.equals(new Visitor("201", "Alex", 21)), "visitor identity uses ID");
        try {
            new Visitor("not-numeric", "Invalid", 20);
            throw new IllegalStateException("Invalid ID was accepted.");
        } catch (IllegalArgumentException exception) {
            System.out.println("Invalid person rejected: " + exception.getMessage());
            check(true, "invalid IDs cannot create a person");
        }
    }

    private static void demonstrateAttractions() {
        heading(2, "Attractions and inspections");
        Staff staff = new Staff("102", "Morgan Chen", 41, "Safety inspector");
        Ride ride = new Ride("R2", "River Rapids", 2);
        Show show = new Show("S2", "Bird Show", 3);
        Toilet toilet = new Toilet("North entrance toilets");
        ride.assignOperator(staff);
        ride.removeOperator();
        check(ride.getOperator() == null, "operator can be removed");
        ride.assignOperator(staff);
        show.assignOperator(staff);
        staff.performInspection(ride, "Passed: restraints and emergency stop checked");
        staff.performInspection(toilet, "Passed: water and hygiene checked");
        check(!ride.isClosedForInspection() && !toilet.isClosedForInspection(),
                "facilities reopen after their inspections");
        check(ride.getLastInspectionResult().contains("restraints"), "ride result is retained");
        toilet.beginInspection();
        check(!toilet.use(), "a closed toilet cannot be used");
        toilet.finishInspection("Morgan Chen: follow-up check completed");
        check(toilet.use(), "the toilet can be used after inspection");
        System.out.println(ride);
        System.out.println(show);
        System.out.println(toilet);
    }

    private static void demonstrateWaitingLine() {
        heading(3, "The FIFO waiting line");
        Ride ride = new Ride("R3", "Carousel", 2);
        List<Visitor> visitors = sampleVisitors();
        for (Visitor visitor : visitors) {
            ride.addToQueue(visitor);
        }
        ride.displayQueue();
        check(ride.removeNextVisitor().equals(visitors.get(0)), "first arrival leaves first");
        ride.displayQueue();
        check(ride.getQueueSize() == 2, "removal reduces the queue size");
        ride.removeNextVisitor();
        ride.removeNextVisitor();
        check(ride.removeNextVisitor() == null, "empty queue is handled safely");
    }

    private static void demonstrateHistory() {
        heading(4, "Visit history and two ordering strategies");
        Show show = new Show("S4", "Magic Show", 3);
        List<Visitor> visitors = sampleVisitors();
        show.recordVisit(visitors.get(2));
        show.recordVisit(visitors.get(1));
        show.recordVisit(visitors.get(0));
        show.recordVisit(visitors.get(0));
        check(show.hasVisited(new Visitor("201", "Alex", 21)), "a separate object with the same ID is found");
        check(!show.hasVisited(new Visitor("299", "Taylor", 25)), "a visitor absent from history is not found");
        check(show.reportHistoryCount() == 4, "repeat visits remain separate admissions");
        List<Visitor> original = show.getHistory();
        show.displayHistory();
        show.displayHistoryByAge();
        show.displayHistoryByNameAndTicket();
        check(original.equals(show.getHistory()), "sorted displays preserve the original history");
    }

    private static void demonstrateCycles() {
        heading(5, "Operating rides and shows");
        Staff staff = new Staff("105", "Sam Green", 32);
        Ride ride = new Ride("R5", "Coastal Coaster", 2);
        Show show = new Show("S5", "Evening Theatre", 2);
        check(ride.runCycle() == -1, "ride refuses without an operator");
        ride.assignOperator(staff);
        check(ride.runCycle() == -1, "ride refuses an empty queue");
        for (Visitor visitor : sampleVisitors()) {
            ride.addToQueue(visitor);
        }
        displayState("Ride before cycles", ride);
        ride.beginInspection();
        check(ride.runCycle() == -1 && ride.getQueueSize() == 3 && ride.getCycleCount() == 0,
                "inspection blocks service without changing the queue or cycle count");
        ride.finishInspection("Sam Green: passed operational check");
        check(ride.runCycle() == 2, "ride serves at most its capacity");
        check(ride.runCycle() == 1, "ride serves a final partial batch");
        check(ride.runCycle() == -1 && ride.getCycleCount() == 2,
                "a refused cycle is not counted");
        displayState("Ride after cycles", ride);
        check(show.runCycle() == -1, "show also needs an operator");
        show.assignOperator(staff);
        displayState("Show before cycles", show);
        check(show.runCycle() == 0 && show.getCycleCount() == 1,
                "an empty performance goes ahead and counts as a cycle");
        for (Visitor visitor : sampleVisitors()) {
            show.addToQueue(visitor);
        }
        check(show.runCycle() == 2 && show.runCycle() == 1,
                "show respects its audience capacity");
        displayState("Show after cycles", show);
    }

    private static void demonstrateParkManagement() {
        heading(6, "Managing the whole park");
        ThemePark park = new ThemePark("Harbour Adventure Park");
        Staff staff = new Staff("106", "Robin Park", 35);
        List<Visitor> visitors = sampleVisitors();
        Ride first = new Ride("R61", "Big Wheel", 2);
        Ride second = new Ride("R62", "Mini Train", 2);
        Show show = new Show("S6", "Sea Life Show", 3);
        first.recordVisit(visitors.get(0));
        park.registerAttraction(first);
        park.registerAttraction(second);
        park.registerAttraction(show);
        check(park.findAttraction("S6") == show, "ID lookup returns the correct attraction");
        check(park.findAttraction("MISSING") == null, "missing attraction lookup is handled");
        check(!park.registerAttraction(new Ride("R61", "Duplicate ID", 1)),
                "a duplicate ID cannot overwrite an attraction");
        first.assignOperator(staff);
        second.assignOperator(staff);
        show.assignOperator(staff);
        first.addToQueue(visitors.get(0));
        first.runCycle();
        first.addToQueue(visitors.get(0));
        first.runCycle();
        show.addToQueue(new Visitor("201", "Alex", 21));
        show.addToQueue(visitors.get(1));
        show.runCycle();
        second.addToQueue(visitors.get(2));
        second.runCycle();
        park.reportAttendance();
        check(first.getHistoryCount() == 3, "same person on three cycles counts as three seats");
        check(park.getTotalAdmissions() == 6, "park total includes existing and new admissions");
        check(park.getDistinctVisitorCount() == 3, "visitors are deduplicated across the park");
    }

    private static void demonstrateStorage() throws IOException {
        heading(7, "Backing up and restoring the park");
        File directory = new File("data");
        if (!directory.isDirectory() && !directory.mkdirs()) {
            throw new IOException("Cannot create the demonstration data directory.");
        }
        ThemePark original = new ThemePark("Harbour | Adventure 100%");
        Staff staff = new Staff("107", "Jamie Li", 29, "Senior operator");
        Ride ride = new Ride("R7", "River Ride", 2);
        Show show = new Show("S7", "Music Show", 1);
        original.registerAttraction(ride);
        original.registerAttraction(show);
        for (Attraction attraction : original.getAttractions()) {
            attraction.assignOperator(staff);
            for (Visitor visitor : sampleVisitors()) {
                attraction.addToQueue(visitor);
            }
            attraction.runCycle();
            displayState("Before backup", attraction);
        }
        staff.performInspection(ride, "Passed: daily safety check");
        ride.beginInspection();
        File backup = new File(directory, "park-backup.txt");
        check(ParkStorage.save(original, backup), "backup succeeds");
        ThemePark restored = ParkStorage.load(backup);
        for (Attraction attraction : restored.getAttractions()) {
            displayState("After restore", attraction);
        }
        check(ParkStorage.snapshot(original).equals(ParkStorage.snapshot(restored)),
                "every persisted field, queue position and history entry matches");
        check(restored.getTotalAdmissions() == original.getTotalAdmissions(),
                "restored shared counter matches the saved histories");
        Ride restoredRide = (Ride) restored.findAttraction("R7");
        check(restoredRide.isClosedForInspection() && restoredRide.runCycle() == -1,
                "an unfinished inspection stays closed after restart");
        restoredRide.finishInspection("Jamie Li: resumed inspection completed");
        check(restoredRide.runCycle() == 1, "restored attractions remain operational");

        File corrupt = new File(directory, "park-corrupted.txt");
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(corrupt), "UTF-8"))) {
            for (String line : ParkStorage.snapshot(original)) {
                writer.write(line);
                writer.newLine();
                if (line.startsWith("ATTRACTION|RIDE|")) {
                    writer.write("BROKEN RECORD\nQUEUE|R7|999|Invalid age|not-a-number|Standard\n");
                    writer.write("HISTORY|UNKNOWN|998|Unknown attraction|20|Standard\n");
                }
            }
        }
        ThemePark recovered = ParkStorage.load(corrupt);
        check(ParkStorage.snapshot(original).equals(ParkStorage.snapshot(recovered)),
                "valid records after corrupted lines are recovered");
        File missing = new File(directory, "missing-" + System.nanoTime() + ".txt");
        check(ParkStorage.load(missing).getAttractionCount() == 0,
                "a missing file produces an empty park without crashing");
        check(!ParkStorage.save(original, directory), "an unwritable destination is reported safely");
    }

    private static void demonstrateConcurrency() {
        heading(8, "Running attractions concurrently");
        ThemePark park = new ThemePark("Concurrent Adventure Park");
        Ride ride = new Ride("R8", "Rapid Coaster", 2);
        Show show = new Show("S8", "Live Stage", 3);
        ride.assignOperator(new Staff("108", "Casey Wood", 31));
        show.assignOperator(new Staff("109", "Drew Hill", 27));
        park.registerAttraction(ride);
        park.registerAttraction(show);
        for (int i = 1; i <= 5; i++) {
            ride.addToQueue(new Visitor("80" + i, "Guest " + i, 20 + i));
        }
        show.addToQueue(new Visitor("801", "Guest 1", 21));
        for (int i = 6; i <= 8; i++) {
            show.addToQueue(new Visitor("80" + i, "Guest " + i, 20 + i));
        }
        System.out.println("Expected admissions: 5 ride + 4 show = 9; distinct visitors = 8.");
        check(park.runConcurrently(3), "all attraction workers complete successfully");
        park.reportAttendance();
        check(park.getTotalAdmissions() == 9, "synchronised shared total is exactly nine");
        check(park.getDistinctVisitorCount() == 8, "the shared visitor is counted once for distinct people");
        check(ride.getQueueSize() == 0 && show.getQueueSize() == 0, "both queues are drained");
        check(ride.getCycleCount() == 3 && show.getCycleCount() == 3,
                "all three cycles run, including the show's empty last performance");
    }

    private static List<Visitor> sampleVisitors() {
        List<Visitor> visitors = new ArrayList<Visitor>();
        visitors.add(new Visitor("201", "Alex", 21, "Standard"));
        visitors.add(new Visitor("202", "Alex", 17, "VIP"));
        visitors.add(new Visitor("203", "Blair", 30, "Standard"));
        return visitors;
    }

    private static void heading(int part, String title) {
        System.out.println("\n================ PART " + part + ": " + title + " ================");
    }

    private static void displayState(String label, Attraction attraction) {
        System.out.println(label + ": " + attraction);
        attraction.displayQueue();
        attraction.displayHistory();
    }

    private static void check(boolean condition, String description) {
        if (!condition) {
            throw new IllegalStateException("Demonstration failed: " + description);
        }
        checks++;
        System.out.println("[CHECK PASSED] " + description);
    }
}
