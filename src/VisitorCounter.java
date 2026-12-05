/** The shared, thread-safe number of admissions across a park. */
public final class VisitorCounter {
    private int total;

    /** Adds admissions while preventing concurrent updates from being lost. */
    public synchronized void add(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Admissions cannot be negative.");
        }
        total += amount;
    }

    /** Returns a consistent view of the total. */
    public synchronized int getTotal() {
        return total;
    }
}
