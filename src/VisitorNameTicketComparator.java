import java.util.Comparator;

/** Orders visitors by name, then ticket type, independently of age. */
public final class VisitorNameTicketComparator implements Comparator<Visitor> {
    /** Uses the ticket type to break ties between equal names. */
    @Override
    public int compare(Visitor first, Visitor second) {
        int nameOrder = first.getName().compareToIgnoreCase(second.getName());
        if (nameOrder != 0) {
            return nameOrder;
        }
        return first.getTicketType().compareToIgnoreCase(second.getTicketType());
    }
}
