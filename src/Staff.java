/** A member of staff who can operate attractions and inspect facilities. */
public final class Staff extends Person {
    private final String role;

    /** Creates a staff member with the default operator role. */
    public Staff(String id, String name, int age) {
        this(id, name, age, "Attraction operator");
    }

    /** Creates a staff member with a particular role. */
    public Staff(String id, String name, int age, String role) {
        super(id, name, age);
        this.role = requireText(role, "Staff role");
    }

    /** Returns the staff member's role. */
    public String getRole() {
        return role;
    }

    /**
     * Inspects any facility implementing Inspectable and records its outcome.
     * The facility visibly remains closed between beginning and finishing.
     */
    public boolean performInspection(Inspectable facility, String result) {
        if (facility == null) {
            throw new IllegalArgumentException("An inspection needs a facility.");
        }
        String checkedResult = requireText(result, "Inspection result");
        if (!facility.beginInspection()) {
            System.out.println(getName() + " could not begin another inspection of "
                    + facility.getName() + ".");
            return false;
        }
        try {
            System.out.println(getName() + " is inspecting " + facility.getName()
                    + "; closed during inspection = " + facility.isClosedForInspection());
        } finally {
            facility.finishInspection(getName() + ": " + checkedResult);
        }
        return true;
    }

    /** Returns all staff details. */
    @Override
    public String toString() {
        return "Staff{id=" + getId() + ", name='" + getName()
                + "', age=" + getAge() + ", role='" + role + "'}";
    }
}
