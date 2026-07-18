/**
 * Grade.java
 *
 * The letter grades a course can carry, each mapped to its grade point on a
 * 5.0 scale (A = 5 down to F = 0). Using an enum makes an invalid grade
 * impossible to construct and keeps the grade-to-point mapping in one place,
 * which the GPA calculation relies on.
 */
public enum Grade {
    A(5),
    B(4),
    C(3),
    D(2),
    E(1),
    F(0);

    private final int points;

    Grade(int points) {
        this.points = points;
    }

    /** @return the grade point (0-5) used when computing the GPA. */
    public int getPoints() {
        return points;
    }
}
