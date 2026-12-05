/** A non-attraction facility that shares the inspection contract with rides. */
public final class Toilet implements Inspectable {
    private final String name;
    private boolean closedForInspection;
    private String lastInspectionResult = "Not yet inspected";

    /** Creates a named toilet facility. */
    public Toilet(String name) {
        this.name = Person.requireText(name, "Toilet name");
    }

    @Override
    public String getName() { return name; }

    @Override
    public synchronized boolean beginInspection() {
        if (closedForInspection) {
            System.out.println(name + ": inspection already underway.");
            return false;
        }
        closedForInspection = true;
        System.out.println(name + ": inspection started; toilet is CLOSED.");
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
        System.out.println(name + ": inspection finished: " + checked + "; toilet is OPEN.");
    }

    @Override
    public synchronized boolean isClosedForInspection() { return closedForInspection; }

    @Override
    public synchronized String getLastInspectionResult() { return lastInspectionResult; }

    /** Attempts to use the facility, refusing access while it is being inspected. */
    public synchronized boolean use() {
        if (closedForInspection) {
            System.out.println(name + ": use refused while closed for inspection.");
            return false;
        }
        System.out.println(name + ": facility used.");
        return true;
    }

    @Override
    public synchronized String toString() {
        return "Toilet{name='" + name + "', closed=" + closedForInspection
                + ", lastInspection='" + lastInspectionResult + "'}";
    }
}
