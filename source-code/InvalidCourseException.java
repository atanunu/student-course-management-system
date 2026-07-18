/**
 * InvalidCourseException.java
 *
 * Custom checked exception used to signal invalid course data (empty fields,
 * a non-positive unit, a non-numeric unit) or a duplicate course code.
 *
 * Using a dedicated exception type lets the rest of the program handle these
 * "bad input" situations distinctly from unexpected runtime errors, and keeps
 * validation messages in one, user-friendly place.
 */
public class InvalidCourseException extends Exception {

    private static final long serialVersionUID = 1L;

    public InvalidCourseException(String message) {
        super(message);
    }
}
