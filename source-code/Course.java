import java.util.regex.Pattern;

/**
 * Course.java
 *
 * Model class representing a single course a student is taking for the semester.
 *
 * Demonstrates:
 *   - Encapsulation (private fields exposed through getters).
 *   - String processing (trimming, upper-casing, regex format checking).
 *   - Validation that guarantees a Course object is always in a valid state.
 *   - Serialization to/from a single text line for file storage.
 */
public class Course {

    /** Delimiter used when a course is written to / read from a file. */
    public static final String DELIMITER = "|";

    /** Valid course-code shape: 2-4 letters followed by 3 digits, e.g. COS201. */
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z]{2,4}\\d{3}$");

    private final String code;
    private final String title;
    private final int unit;
    private final Grade grade;
    private final String semester;

    /**
     * Create a validated Course.
     *
     * @throws InvalidCourseException if the code is empty or badly formatted, the
     *                                title/semester are empty or contain the '|'
     *                                delimiter, the unit is not positive, or the
     *                                grade is null.
     */
    public Course(String code, String title, int unit, Grade grade, String semester)
            throws InvalidCourseException {
        // ---- String processing + validation ----
        if (code == null || code.trim().isEmpty()) {
            throw new InvalidCourseException("Course code must not be empty.");
        }
        String normalisedCode = code.trim().toUpperCase();
        if (!CODE_PATTERN.matcher(normalisedCode).matches()) {
            throw new InvalidCourseException(
                "Course code must be 2-4 letters followed by 3 digits (e.g. COS201).");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new InvalidCourseException("Course title must not be empty.");
        }
        if (title.contains(DELIMITER)) {
            throw new InvalidCourseException("Course title must not contain the '" + DELIMITER + "' character.");
        }
        if (unit <= 0) {
            throw new InvalidCourseException("Unit must be a positive whole number.");
        }
        if (grade == null) {
            throw new InvalidCourseException("A grade must be selected.");
        }
        if (semester == null || semester.trim().isEmpty()) {
            throw new InvalidCourseException("Semester must not be empty.");
        }
        if (semester.contains(DELIMITER)) {
            throw new InvalidCourseException("Semester must not contain the '" + DELIMITER + "' character.");
        }
        this.code = normalisedCode;
        this.title = title.trim();
        this.unit = unit;
        this.grade = grade;
        this.semester = semester.trim();
    }

    public String getCode() {
        return code;
    }

    public String getTitle() {
        return title;
    }

    public int getUnit() {
        return unit;
    }

    public Grade getGrade() {
        return grade;
    }

    public String getSemester() {
        return semester;
    }

    /** Human-readable form used in dialogs and messages. */
    @Override
    public String toString() {
        return code + " - " + title + " (" + unit + " unit" + (unit == 1 ? "" : "s")
            + ", Grade " + grade.name() + ", " + semester + ")";
    }

    /** Serialise this course to a single storable line: {@code CODE|Title|Unit|Grade|Semester}. */
    public String toDataLine() {
        return code + DELIMITER + title + DELIMITER + unit + DELIMITER + grade.name()
            + DELIMITER + semester;
    }

    /**
     * Rebuild a Course from a stored data line ({@code CODE|Title|Unit|Grade|Semester}).
     *
     * @throws InvalidCourseException if the line is malformed (wrong number of
     *                                fields, a non-numeric unit, or an unknown grade).
     */
    public static Course fromDataLine(String line) throws InvalidCourseException {
        if (line == null) {
            throw new InvalidCourseException("Cannot parse a null line.");
        }
        // Split on the (escaped) pipe, keeping trailing empties so we can detect
        // a wrong field count instead of silently accepting bad data.
        String[] parts = line.split("\\" + DELIMITER, -1);
        if (parts.length != 5) {
            throw new InvalidCourseException(
                "Expected 5 fields but found " + parts.length + " in: " + line);
        }
        int parsedUnit;
        try {
            parsedUnit = Integer.parseInt(parts[2].trim());
        } catch (NumberFormatException e) {
            throw new InvalidCourseException("Unit is not a whole number in: " + line);
        }
        Grade parsedGrade;
        try {
            parsedGrade = Grade.valueOf(parts[3].trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidCourseException("Unknown grade '" + parts[3].trim() + "' in: " + line);
        }
        return new Course(parts[0], parts[1], parsedUnit, parsedGrade, parts[4]);
    }
}
