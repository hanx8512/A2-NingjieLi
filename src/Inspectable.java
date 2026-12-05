/** A contract for facilities that must close while staff inspect them. */
public interface Inspectable {
    /** Returns the facility's display name. */
    String getName();

    /** Closes the facility; returns false if an inspection is already underway. */
    boolean beginInspection();

    /** Records the outcome and reopens a facility currently under inspection. */
    void finishInspection(String result);

    /** Returns whether the facility is closed for an inspection. */
    boolean isClosedForInspection();

    /** Returns the latest result, or Not yet inspected before the first inspection. */
    String getLastInspectionResult();
}
