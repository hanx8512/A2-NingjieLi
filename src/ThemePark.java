import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Manages attractions by ID, distinct visitors and a shared admission counter. */
public final class ThemePark {
    private final String name;
    private final Map<String, Attraction> attractions = new HashMap<String, Attraction>();
    private final VisitorCounter admissionCounter = new VisitorCounter();

    /** Creates an empty park. */
    public ThemePark(String name) {
        this.name = Person.requireText(name, "Park name");
    }

    /** Returns the park's name. */
    public String getName() { return name; }

    /** Registers a new attraction without overwriting an existing ID. */
    public synchronized boolean registerAttraction(Attraction attraction) {
        if (attraction == null) {
            throw new IllegalArgumentException("Attraction must not be null.");
        }
        if (attractions.containsKey(attraction.getId())) {
            System.out.println(name + ": registration refused; duplicate ID " + attraction.getId());
            return false;
        }
        attraction.attachCounter(admissionCounter);
        attractions.put(attraction.getId(), attraction);
        System.out.println(name + ": registered " + attraction.getType() + " " + attraction.getId());
        return true;
    }

    /** Looks up an attraction directly by its ID, returning null if absent. */
    public synchronized Attraction findAttraction(String id) {
        Attraction found = attractions.get(id);
        System.out.println(name + ": lookup " + id + " -> "
                + (found == null ? "not found" : found.getName()));
        return found;
    }

    /** Returns a separate list ordered by ID for repeatable reports and backups. */
    public synchronized List<Attraction> getAttractions() {
        List<Attraction> result = new ArrayList<Attraction>(attractions.values());
        Collections.sort(result, new Comparator<Attraction>() {
            @Override
            public int compare(Attraction first, Attraction second) {
                return first.getId().compareTo(second.getId());
            }
        });
        return result;
    }

    /** Returns how many attractions are registered. */
    public synchronized int getAttractionCount() { return attractions.size(); }

    /** Combines histories using visitor ID equality, counting each person once. */
    public int getDistinctVisitorCount() {
        Set<Visitor> visitors = new HashSet<Visitor>();
        for (Attraction attraction : getAttractions()) {
            visitors.addAll(attraction.getHistory());
        }
        return visitors.size();
    }

    /** Returns admissions, including repeated visits at any attraction. */
    public int getTotalAdmissions() { return admissionCounter.getTotal(); }

    /** Prints per-attraction admissions and both park-wide counts. */
    public void reportAttendance() {
        System.out.println("Attendance report: " + name);
        for (Attraction attraction : getAttractions()) {
            attraction.reportHistoryCount();
        }
        System.out.println("Total admissions (repeat visits included): " + getTotalAdmissions());
        System.out.println("Distinct visitors: " + getDistinctVisitorCount());
    }

    /**
     * Runs one task per attraction in a worker pool, then waits for every task.
     * Returns false if a task fails or the waiting thread is interrupted.
     */
    public boolean runConcurrently(int cyclesPerAttraction) {
        if (cyclesPerAttraction <= 0) {
            throw new IllegalArgumentException("Cycles must be positive.");
        }
        List<Attraction> snapshot = getAttractions();
        if (snapshot.isEmpty()) {
            System.out.println(name + ": no attractions to run.");
            return true;
        }
        ExecutorService pool = Executors.newFixedThreadPool(Math.min(snapshot.size(), 4));
        List<Future<?>> tasks = new ArrayList<Future<?>>();
        try {
            for (Attraction attraction : snapshot) {
                tasks.add(pool.submit(new AttractionRunner(attraction, cyclesPerAttraction)));
            }
            pool.shutdown();
            for (Future<?> task : tasks) {
                task.get();
            }
            System.out.println(name + ": all workers finished; final total admissions = "
                    + getTotalAdmissions());
            return true;
        } catch (InterruptedException exception) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
            System.out.println(name + ": interrupted while waiting for attractions.");
            return false;
        } catch (ExecutionException exception) {
            pool.shutdownNow();
            System.out.println(name + ": attraction worker failed: " + exception.getCause());
            return false;
        } finally {
            if (!pool.isShutdown()) {
                pool.shutdownNow();
            }
        }
    }
}
