import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

/**
 * Shared state and batch-serving behaviour for rides and shows.
 * Mutable state is protected by the attraction's monitor. Collection getters
 * return copies, so callers cannot change the queue or history indirectly.
 */
public abstract class Attraction {
    private final String id;
    private final String name;
    private final int capacity;
    private final Queue<Visitor> waitingLine = new LinkedList<Visitor>();
    private final List<Visitor> history = new ArrayList<Visitor>();
    private Staff operator;
    private int cycleCount;
    private VisitorCounter parkCounter;

    /** Creates an attraction with a positive per-cycle capacity. */
    protected Attraction(String id, String name, int capacity) {
        this.id = Person.requireText(id, "Attraction ID");
        this.name = Person.requireText(name, "Attraction name");
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive.");
        }
        this.capacity = capacity;
    }

    /** Returns the unique lookup key. */
    public final String getId() { return id; }

    /** Returns the display name. */
    public final String getName() { return name; }

    /** Returns the maximum visitors served in a cycle. */
    public final int getCapacity() { return capacity; }

    /** Returns the current operator, or null when unassigned. */
    public final synchronized Staff getOperator() { return operator; }

    /** Returns completed cycles, including empty show performances. */
    public final synchronized int getCycleCount() { return cycleCount; }

    /** Returns how many visitors are still waiting. */
    public final synchronized int getQueueSize() { return waitingLine.size(); }

    /** Returns admissions, including repeat visits by the same person. */
    public final synchronized int getHistoryCount() { return history.size(); }

    /** Returns the kind of attraction for display and persistence. */
    public abstract String getType();

    /** Supplies a specific reason to refuse a cycle, or null to allow it. */
    protected abstract String getRefusalReason();

    /** Assigns an operator. */
    public final synchronized void assignOperator(Staff staff) {
        if (staff == null) {
            throw new IllegalArgumentException("Use removeOperator to clear an operator.");
        }
        operator = staff;
        log("operator assigned: " + staff);
    }

    /** Removes the operator, preventing further cycles until reassigned. */
    public final synchronized void removeOperator() {
        operator = null;
        log("operator removed.");
    }

    /** Adds a visitor at the tail of the unbounded FIFO queue. */
    public final synchronized void addToQueue(Visitor visitor) {
        requireVisitor(visitor);
        waitingLine.offer(visitor);
        log("joined queue: " + visitor);
    }

    /**
     * Removes the next waiting visitor, or returns null for an empty queue.
     * Running a cycle is responsible for also recording the completed visit.
     */
    public final synchronized Visitor removeNextVisitor() {
        Visitor visitor = waitingLine.poll();
        if (visitor == null) {
            log("cannot take next visitor: queue is empty.");
        } else {
            log("taken from front of queue: " + visitor);
        }
        return visitor;
    }

    /** Returns a copy in FIFO order. */
    public final synchronized List<Visitor> getWaitingVisitors() {
        return new ArrayList<Visitor>(waitingLine);
    }

    /** Displays waiting visitors in arrival order. */
    public final synchronized void displayQueue() {
        displayVisitors("waiting line (" + waitingLine.size() + ")", getWaitingVisitors());
    }

    /** Records one admission, preserving repeated visits. */
    public final synchronized void recordVisit(Visitor visitor) {
        requireVisitor(visitor);
        history.add(visitor);
        if (parkCounter != null) {
            parkCounter.add(1);
        }
        log("visit recorded: " + visitor);
    }

    /** Reports whether a visitor's ID occurs in this history. */
    public final synchronized boolean hasVisited(Visitor visitor) {
        requireVisitor(visitor);
        boolean found = history.contains(visitor);
        log("history contains visitor " + visitor.getId() + ": " + found);
        return found;
    }

    /** Prints and returns the number of recorded admissions. */
    public final synchronized int reportHistoryCount() {
        log("recorded admissions = " + history.size());
        return history.size();
    }

    /** Returns a copy of the history in admission order. */
    public final synchronized List<Visitor> getHistory() {
        return new ArrayList<Visitor>(history);
    }

    /** Displays the history in its original admission order. */
    public final synchronized void displayHistory() {
        displayVisitors("history in admission order", history);
    }

    /** Sorts a copy by natural age order, preserving the original history. */
    public final synchronized void displayHistoryByAge() {
        List<Visitor> ordered = getHistory();
        Collections.sort(ordered);
        displayVisitors("history by age", ordered);
    }

    /** Sorts a copy by name and then ticket type. */
    public final synchronized void displayHistoryByNameAndTicket() {
        List<Visitor> ordered = getHistory();
        Collections.sort(ordered, new VisitorNameTicketComparator());
        displayVisitors("history by name, then ticket type", ordered);
    }

    /**
     * Runs one cycle using the subclass's rule and the shared serving logic.
     * Returns admissions, or -1 when the cycle is refused. An empty show returns 0.
     */
    public final synchronized int runCycle() {
        String reason = operator == null ? "no operator is assigned" : getRefusalReason();
        if (reason != null) {
            log("cycle refused: " + reason + ".");
            return -1;
        }
        int served = 0;
        while (served < capacity && !waitingLine.isEmpty()) {
            recordVisit(removeNextVisitor());
            served++;
        }
        cycleCount++;
        log("cycle " + cycleCount + " completed; served " + served
                + "; waiting " + waitingLine.size() + ".");
        return served;
    }

    /** Connects an attraction to one park and includes its existing history. */
    final synchronized void attachCounter(VisitorCounter counter) {
        if (parkCounter != null) {
            throw new IllegalStateException("This attraction already belongs to a park.");
        }
        parkCounter = counter;
        parkCounter.add(history.size());
    }

    /** Restores a validated saved cycle count without running extra cycles. */
    final synchronized void restoreCycleCount(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("Cycle count cannot be negative.");
        }
        cycleCount = count;
        log("restored cycle count = " + count);
    }

    /** Prints a message labelled with the attraction and current worker. */
    protected final void log(String message) {
        System.out.println("[" + id + " | " + name + " | "
                + Thread.currentThread().getName() + "] " + message);
    }

    private void displayVisitors(String label, List<Visitor> visitors) {
        log(label + ":");
        Iterator<Visitor> iterator = visitors.iterator();
        if (!iterator.hasNext()) {
            System.out.println("  (empty)");
        }
        while (iterator.hasNext()) {
            System.out.println("  " + iterator.next());
        }
    }

    private static void requireVisitor(Visitor visitor) {
        if (visitor == null) {
            throw new IllegalArgumentException("Visitor must not be null.");
        }
    }

    /** Returns the attraction's current operating summary. */
    @Override
    public synchronized String toString() {
        return getType() + "{id='" + id + "', name='" + name + "', capacity="
                + capacity + ", operator=" + operator + ", waiting=" + waitingLine.size()
                + ", admissions=" + history.size() + ", cycles=" + cycleCount + "}";
    }
}
