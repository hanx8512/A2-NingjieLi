/** A visitor whose identity is their ID and whose natural order is age. */
public final class Visitor extends Person implements Comparable<Visitor> {
    private final String ticketType;

    /** Creates a visitor with a Standard ticket. */
    public Visitor(String id, String name, int age) {
        this(id, name, age, "Standard");
    }

    /** Creates a visitor with an explicitly chosen ticket type. */
    public Visitor(String id, String name, int age, String ticketType) {
        super(id, name, age);
        this.ticketType = requireText(ticketType, "Ticket type");
    }

    /** Returns the ticket type. */
    public String getTicketType() {
        return ticketType;
    }

    /**
     * Orders by ascending age, then ID for a repeatable order between peers.
     * This order is used for lists; identity is determined separately by ID.
     */
    @Override
    public int compareTo(Visitor other) {
        int ageOrder = Integer.compare(getAge(), other.getAge());
        return ageOrder != 0 ? ageOrder : getId().compareTo(other.getId());
    }

    /** Recognises the same visitor even when represented by another object. */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Visitor)) {
            return false;
        }
        Visitor visitor = (Visitor) other;
        return getId().equals(visitor.getId());
    }

    /** Uses the same identity field as equals for hash-based collections. */
    @Override
    public int hashCode() {
        return getId().hashCode();
    }

    /** Returns all visitor details in a readable form. */
    @Override
    public String toString() {
        return "Visitor{id=" + getId() + ", name='" + getName()
                + "', age=" + getAge() + ", ticket='" + ticketType + "'}";
    }
}
