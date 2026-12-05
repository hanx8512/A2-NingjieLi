/** A worker that runs a fixed number of cycles for one attraction. */
public final class AttractionRunner implements Runnable {
    private final Attraction attraction;
    private final int cycles;

    /** Creates a worker with a positive number of cycles. */
    public AttractionRunner(Attraction attraction, int cycles) {
        if (attraction == null || cycles <= 0) {
            throw new IllegalArgumentException("A worker needs an attraction and positive cycles.");
        }
        this.attraction = attraction;
        this.cycles = cycles;
    }

    /** Runs cycles on the assigned pool thread and responds to interruption. */
    @Override
    public void run() {
        System.out.println(Thread.currentThread().getName() + " started " + attraction.getName());
        for (int i = 0; i < cycles; i++) {
            if (Thread.currentThread().isInterrupted()) {
                return;
            }
            attraction.runCycle();
            if (i + 1 < cycles) {
                try {
                    // A short turnaround makes the independent workers visible in the log.
                    Thread.sleep(10);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
        System.out.println(Thread.currentThread().getName() + " finished " + attraction.getName());
    }
}
