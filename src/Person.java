/**
 * Common, validated information for a person in the park.
 * Identity and personal details are immutable after construction.
 */
public abstract class Person {
    private final String id;
    private final String name;
    private final int age;

    /** Creates a person with a numeric identifier and an age from 0 to 130. */
    protected Person(String id, String name, int age) {
        if (id == null || !id.matches("[0-9]+")) {
            throw new IllegalArgumentException("A person's ID must contain digits only.");
        }
        if (age < 0 || age > 130) {
            throw new IllegalArgumentException("Age must be between 0 and 130.");
        }
        this.id = id;
        this.name = requireText(name, "Name");
        this.age = age;
    }

    /** Returns the ID, preserving any leading zeroes. */
    public final String getId() {
        return id;
    }

    /** Returns the person's name. */
    public final String getName() {
        return name;
    }

    /** Returns the person's age. */
    public final int getAge() {
        return age;
    }

    /** Validates a required text value before an object is changed. */
    protected static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " must not be blank.");
        }
        return value.trim();
    }
}
