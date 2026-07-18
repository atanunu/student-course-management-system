/**
 * DegreeClass.java
 *
 * The degree classifications used on a 5.0 CGPA scale (as used by many Nigerian
 * universities), each with the minimum CGPA that earns it. {@link #classify}
 * turns a CGPA into its class by returning the first band the score qualifies
 * for, which keeps the boundaries in one authoritative place.
 */
public enum DegreeClass {
    FIRST_CLASS("First Class", 4.50),
    SECOND_CLASS_UPPER("Second Class (Upper Division)", 3.50),
    SECOND_CLASS_LOWER("Second Class (Lower Division)", 2.40),
    THIRD_CLASS("Third Class", 1.50),
    PASS("Pass", 1.00),
    FAIL("Fail", 0.00);

    private final String label;
    private final double minimum;

    DegreeClass(String label, double minimum) {
        this.label = label;
        this.minimum = minimum;
    }

    public String getLabel() {
        return label;
    }

    public double getMinimum() {
        return minimum;
    }

    /** @return the degree class a given CGPA earns (bands checked high to low). */
    public static DegreeClass classify(double cgpa) {
        for (DegreeClass band : values()) {   // declared high-to-low
            if (cgpa >= band.minimum) {
                return band;
            }
        }
        return FAIL;
    }
}
