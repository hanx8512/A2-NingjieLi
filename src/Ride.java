/** A ride runs only when staffed, open and serving at least one waiting visitor. */
public final class Ride extends Attraction implements Inspectable {
    private boolean closedForInspection;
    private String lastInspectionResult = "Not yet inspected";

    /** Creates a ride with its own capacity. */
    public Ride(String id, String name, int capacity) {
        super(id, name, capacity);
    }

    @Override
    public String getType() { return "RIDE"; }

    @Override
    protected synchronized String getRefusalReason() {
        if (closedForInspection) {
            return "closed for inspection";
        }
        return getQueueSize() == 0 ? "queue is empty" : null;
    }

    @Override
    public synchronized boolean beginInspection() {
        if (closedForInspection) {
            log("inspection not started: already closed for inspection.");
            return false;
        }
        closedForInspection = true;
        log("inspection started; ride is CLOSED.");
        return true;
    }

    @Override
    public synchronized void finishInspection(String result) {
        String checked = Person.requireText(result, "Inspection result");
        if (!closedForInspection) {
            throw new IllegalStateException("No inspection is currently underway.");
        }
        lastInspectionResult = checked;
        closedForInspection = false;
        log("inspection finished: " + checked + "; ride is OPEN.");
    }

    @Override
    public synchronized boolean isClosedForInspection() { return closedForInspection; }

    @Override
    public synchronized String getLastInspectionResult() { return lastInspectionResult; }

    /** Restores the last outcome and preserves an unfinished inspection closure. */
    synchronized void restoreInspectionState(boolean closed, String result) {
        lastInspectionResult = Person.requireText(result, "Inspection result");
        closedForInspection = closed;
        log("inspection state restored; closed = " + closed + "; result = " + result);
    }
}
