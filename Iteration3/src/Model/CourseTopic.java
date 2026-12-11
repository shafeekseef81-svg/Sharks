package Model;

/**
 * The course topics a question can belong to, from the list in the Assignment 6 brief (bonus B3, Learning
 * Loop). Question Management shows how many questions each topic has per level, so gaps are easy to see.
 * Owner: Mohamed Zereny.
 */
public enum CourseTopic {
    DEVELOPMENT_METHODS("Development methods"),
    REQUIREMENTS("Requirements"),
    REVIEWS("Reviews and inspections"),
    ARCHITECTURE("Architecture and design"),
    TESTING("Testing and QA"),
    MAINTENANCE("Maintenance");

    private final String label;

    CourseTopic(String label) {
        this.label = label;
    }

    /** @return the name shown to the administrator */
    public String label() {
        return label;
    }

    /**
     * @param name a stored {@link #name()}, or null
     * @return that topic, or null when there is none or it is not known (a database written by a later
     *         version must not stop this one from reading its questions)
     */
    public static CourseTopic fromName(String name) {
        if (name == null) {
            return null;
        }
        for (CourseTopic t : values()) {
            if (t.name().equals(name)) {
                return t;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return label;
    }
}
