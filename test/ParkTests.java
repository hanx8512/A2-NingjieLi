import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Behavioural regression checks, runnable without a third-party test library. */
public final class ParkTests {
    private static int checks;
    private static final List<String> completed = new ArrayList<String>();

    private ParkTests() { }

    /** Runs boundary, persistence and concurrency checks; fails with a nonzero exit. */
    public static void main(String[] args) throws Exception {
        PrintStream console = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        try (PrintStream quiet = new PrintStream(captured, true, "UTF-8")) {
            System.setOut(quiet);
            try {
                testPeople();
                testQueuesAndCycles();
                testInspections();
                testParkCounts();
                testPersistence();
                testConcurrentAttractions();
                testSharedCounterContention();
            } catch (Exception | AssertionError failure) {
                console.println(captured.toString("UTF-8"));
                throw failure;
            } finally {
                System.setOut(console);
            }
        }
        for (String result : completed) {
            System.out.println("PASS: " + result);
        }
        System.out.println("All regression checks passed: " + checks);
    }

    private static void testPeople() {
        final Visitor first = new Visitor("001", "Same name", 35, "VIP");
        Visitor sameId = new Visitor("001", "Updated name", 35);
        Set<Visitor> unique = new HashSet<Visitor>();
        unique.add(first);
        unique.add(sameId);
        check(first.equals(sameId) && first.hashCode() == sameId.hashCode(), "identity/hash agreement");
        check(unique.size() == 1, "ID deduplication in a HashSet");
        check(!first.equals(null) && !first.equals("001"), "unrelated values are unequal");
        check("001".equals(first.getId()), "leading zeroes are retained");
        Visitor second = new Visitor("002", "Same name", 50, "Standard");
        List<Visitor> list = new ArrayList<Visitor>();
        list.add(second);
        list.add(first);
        Collections.sort(list);
        check(list.get(0) == first, "age ordering");
        Collections.sort(list, new VisitorNameTicketComparator());
        check(list.get(0) == second, "ticket type breaks name ties independently of age");
        expectInvalid(new Runnable() { public void run() { new Visitor("A1", "Name", 20); } });
        expectInvalid(new Runnable() { public void run() { new Visitor("1", " ", 20); } });
        expectInvalid(new Runnable() { public void run() { new Visitor("1", "Name", -1); } });
        expectInvalid(new Runnable() { public void run() { new Visitor("1", "Name", 131); } });
        expectInvalid(new Runnable() { public void run() { new Staff("1", "Name", 20, ""); } });
        completed.add("people validation, ID equality, natural ordering and two-field ordering");
    }

    private static void testQueuesAndCycles() {
        final Ride ride = new Ride("R", "Test ride", 2);
        Visitor first = new Visitor("1", "First", 20);
        Visitor second = new Visitor("2", "Second", 21);
        Visitor third = new Visitor("3", "Third", 22);
        ride.addToQueue(first);
        ride.addToQueue(second);
        ride.addToQueue(third);
        ride.getWaitingVisitors().clear();
        check(ride.getQueueSize() == 3, "queue cannot be modified through its returned copy");
        check(ride.runCycle() == -1 && ride.getQueueSize() == 3, "unstaffed cycle preserves queue");
        ride.assignOperator(new Staff("10", "Operator", 30));
        check(ride.runCycle() == 2, "capacity-limited batch");
        check(ride.getHistory().get(0) == first && ride.getHistory().get(1) == second, "FIFO service order");
        check(ride.getWaitingVisitors().get(0) == third, "remaining queue retains order");
        ride.getHistory().clear();
        check(ride.getHistoryCount() == 2, "history cannot be changed through returned copy");
        check(ride.runCycle() == 1 && ride.runCycle() == -1, "partial batch then empty refusal");
        check(ride.getCycleCount() == 2, "only successful ride cycles count");
        ride.recordVisit(first);
        check(ride.getHistoryCount() == 4, "repeat admission retained");
        check(ride.hasVisited(new Visitor("1", "First", 20)), "lookup by equivalent object");
        expectInvalid(new Runnable() { public void run() { ride.addToQueue(null); } });
        expectInvalid(new Runnable() { public void run() { new Ride("R", "Bad capacity", 0); } });
        Show show = new Show("S", "Test show", 2);
        check(show.runCycle() == -1, "unstaffed show cannot run");
        show.assignOperator(new Staff("11", "Operator", 32));
        check(show.runCycle() == 0 && show.getCycleCount() == 1, "empty performance counts");
        show.removeOperator();
        check(show.runCycle() == -1 && show.getCycleCount() == 1, "removed operator blocks service");
        completed.add("FIFO, capacity, repeat visits, defensive copies and all cycle refusal rules");
    }

    private static void testInspections() {
        final Ride ride = new Ride("R", "Inspection ride", 2);
        ride.assignOperator(new Staff("1", "Operator", 30));
        ride.addToQueue(new Visitor("2", "Visitor", 20));
        check(ride.beginInspection() && !ride.beginInspection(), "inspection cannot begin twice");
        check(ride.runCycle() == -1 && ride.getHistoryCount() == 0, "closed ride cannot admit visitors");
        expectInvalid(new Runnable() { public void run() { ride.finishInspection(" "); } });
        check(ride.isClosedForInspection(), "invalid outcome does not reopen ride");
        ride.finishInspection("Passed");
        check(ride.runCycle() == 1, "inspection completion restores operation");
        Toilet toilet = new Toilet("Toilet");
        toilet.beginInspection();
        check(!toilet.use(), "inspection blocks toilet use");
        toilet.finishInspection("Passed");
        check(toilet.use(), "toilet reopens");
        Staff inspector = new Staff("3", "Inspector", 40, "Safety");
        check(inspector.performInspection(toilet, "Hygiene passed"), "staff accepts a non-attraction");
        check(toilet.getLastInspectionResult().contains("Inspector"), "outcome records inspector");
        completed.add("inspection closure, outcome validation, reopening and reusable staff contract");
    }

    private static void testParkCounts() {
        final ThemePark park = new ThemePark("Counts");
        final Ride ride = new Ride("R", "Ride", 1);
        Visitor visitor = new Visitor("1", "Visitor", 20);
        ride.recordVisit(visitor);
        park.registerAttraction(ride);
        check(park.getTotalAdmissions() == 1, "registration includes existing history");
        ride.recordVisit(visitor);
        Show show = new Show("S", "Show", 2);
        park.registerAttraction(show);
        show.recordVisit(new Visitor("1", "Visitor", 20));
        check(park.getTotalAdmissions() == 3 && park.getDistinctVisitorCount() == 1,
                "admissions and distinct visitors differ");
        check(!park.registerAttraction(new Show("R", "Duplicate", 2)), "duplicate registration refused");
        check(park.findAttraction("R") == ride && park.findAttraction("absent") == null, "lookup behaviour");
        try {
            new ThemePark("Other").registerAttraction(ride);
            throw new AssertionError("Attraction attached to two parks.");
        } catch (IllegalStateException expected) {
            check(park.getTotalAdmissions() == 3, "one attraction cannot update two park counters");
        }
        park.getAttractions().clear();
        check(park.getAttractionCount() == 2, "returned attraction list cannot clear registry");
        completed.add("key lookup, duplicate IDs, admission totals and distinct visitor counts");
    }

    private static void testPersistence() throws Exception {
        File directory = new File("data/tests");
        check(directory.isDirectory() || directory.mkdirs(), "test data directory available");
        ThemePark original = new ThemePark("Park | 100% literal %7C");
        Ride ride = new Ride("R", "河流 | Ride %7C", 2);
        Show show = new Show("S", "Show", 3);
        original.registerAttraction(ride);
        original.registerAttraction(show);
        ride.assignOperator(new Staff("001", "Lin | Lee", 31, "Operator\nInspector"));
        Visitor visitor = new Visitor("002", "宁杰 | Li", 20, "VIP %25");
        ride.addToQueue(visitor);
        ride.runCycle();
        ride.addToQueue(visitor);
        ride.addToQueue(new Visitor("003", "Second", 24));
        ride.recordVisit(visitor);
        ride.beginInspection();
        File backup = new File(directory, "roundtrip.txt");
        check(ParkStorage.save(original, backup), "backup written");
        ThemePark restored = ParkStorage.load(backup);
        check(ParkStorage.snapshot(original).equals(ParkStorage.snapshot(restored)),
                "all details, Unicode, escaped delimiters, order and duplicates round-trip");
        check(restored.findAttraction("S").getOperator() == null, "absent operator is preserved");
        check(restored.getTotalAdmissions() == 2 && restored.getDistinctVisitorCount() == 1,
                "restored counter and distinct count are correct");
        check(((Ride) restored.findAttraction("R")).isClosedForInspection(), "closure survives restart");

        File corrupt = new File(directory, "corrupt.txt");
        try (PrintWriter writer = new PrintWriter(corrupt, "UTF-8")) {
            for (String line : ParkStorage.snapshot(original)) {
                writer.println(line);
            }
            writer.println("UNKNOWN|record");
            writer.println("QUEUE|R|004|Bad age|oops|Standard");
            writer.println("QUEUE|R|004|Too old|200|Standard");
            writer.println("QUEUE|absent|004|Missing attraction|20|Standard");
            writer.println("ATTRACTION|RIDE|X|Invalid capacity|0|0|false|Never");
            writer.println("ATTRACTION|RIDE|X|Invalid cycle|2|-1|false|Never");
            writer.println("ATTRACTION|RIDE|X|Invalid flag|2|0|maybe|Never");
            writer.println("ATTRACTION|SHOW|X|Invalid inspection|2|0|true|Passed");
            writer.println("ATTRACTION|UNKNOWN|X|Unknown type|2|0|false|");
            writer.println("ATTRACTION|SHOW|R|Duplicate ID|2|0|false|");
            writer.println("OPERATOR|R|005|Duplicate operator|30|Operator");
            writer.println("HISTORY|R|wrong-field-count");
            writer.println("");
            writer.println("HISTORY|S|999|Valid later record|22|Standard");
        }
        ThemePark recovered = ParkStorage.load(corrupt);
        show.recordVisit(new Visitor("999", "Valid later record", 22));
        check(ParkStorage.snapshot(original).equals(ParkStorage.snapshot(recovered)),
                "13 malformed records are skipped without losing a later valid record");
        File badHeader = new File(directory, "bad-header.txt");
        try (PrintWriter writer = new PrintWriter(badHeader, "UTF-8")) {
            writer.println("PARK|99|Unsupported version");
        }
        check(ParkStorage.load(badHeader).getAttractionCount() == 0, "unsupported format handled");
        File missing = new File(directory, "missing-" + System.nanoTime());
        check(ParkStorage.load(missing).getAttractionCount() == 0, "missing file handled");
        check(ParkStorage.load(directory).getAttractionCount() == 0, "unreadable file path handled");
        check(!ParkStorage.save(original, directory), "invalid write destination handled");
        ThemePark empty = new ThemePark("Empty");
        check(ParkStorage.save(empty, backup), "empty park can be saved");
        check(ParkStorage.snapshot(empty).equals(ParkStorage.snapshot(ParkStorage.load(backup))),
                "empty park round-trips");
        completed.add("full UTF-8 persistence, unfinished inspections, malformed records and I/O failures");
    }

    private static void testConcurrentAttractions() {
        ThemePark park = new ThemePark("Concurrent test");
        for (int i = 0; i < 8; i++) {
            Attraction attraction = i % 2 == 0
                    ? new Ride("A" + i, "Ride " + i, 7)
                    : new Show("A" + i, "Show " + i, 7);
            attraction.assignOperator(new Staff("1" + i, "Operator " + i, 30));
            park.registerAttraction(attraction);
            for (int j = 0; j < 250; j++) {
                attraction.addToQueue(new Visitor("9" + j, "Visitor " + j, 25));
            }
        }
        check(park.runConcurrently(36), "pool finishes all eight tasks");
        check(park.getTotalAdmissions() == 2000, "2,000 concurrent admissions counted exactly");
        check(park.getDistinctVisitorCount() == 250, "250 people deduplicated across eight attractions");
        int historyTotal = 0;
        for (Attraction attraction : park.getAttractions()) {
            check(attraction.getQueueSize() == 0 && attraction.getHistoryCount() == 250,
                    "each attraction serves all its visitors");
            check(attraction.getCycleCount() == 36, "capacity and partial final batch are correct");
            historyTotal += attraction.getHistoryCount();
        }
        check(historyTotal == park.getTotalAdmissions(), "shared total equals histories after joining");
        completed.add("eight concurrent attractions: 2,000 admissions, 250 people, no lost visitors");
    }

    private static void testSharedCounterContention() throws Exception {
        final VisitorCounter counter = new VisitorCounter();
        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Future<?>> tasks = new ArrayList<Future<?>>();
        try {
            for (int i = 0; i < 8; i++) {
                tasks.add(pool.submit(new Runnable() {
                    @Override
                    public void run() {
                        for (int j = 0; j < 20000; j++) {
                            counter.add(1);
                        }
                    }
                }));
            }
            pool.shutdown();
            for (Future<?> task : tasks) {
                task.get();
            }
        } finally {
            pool.shutdownNow();
        }
        check(counter.getTotal() == 160000, "160,000 contested counter updates are retained");
        completed.add("shared counter contention: eight workers and 160,000 exact updates");
    }

    private static void expectInvalid(Runnable action) {
        try {
            action.run();
            throw new AssertionError("Invalid input was accepted.");
        } catch (IllegalArgumentException expected) {
            checks++;
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
    }
}
