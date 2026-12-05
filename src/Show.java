/** A staffed show goes ahead even when nobody is waiting. */
public final class Show extends Attraction {
    /** Creates a show with a maximum audience size per performance. */
    public Show(String id, String name, int capacity) {
        super(id, name, capacity);
    }

    @Override
    public String getType() { return "SHOW"; }

    @Override
    protected String getRefusalReason() {
        return null;
    }
}
