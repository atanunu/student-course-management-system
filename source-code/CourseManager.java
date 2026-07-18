import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * CourseManager.java
 *
 * Holds the collection of courses (the "manageable internal structure") and
 * performs every operation on it: add, list, search, edit, delete, total, GPA,
 * save, load and CSV export.
 *
 * The GUI talks only to this class, so all the logic is kept separate from the
 * interface. This class demonstrates:
 *   - Object collaboration (a manager that owns many Course objects).
 *   - Iteration (loops) when saving, loading, exporting and de-duplicating.
 *   - Recursion (searchByCode, computeTotalUnits and computeWeightedPoints).
 *   - File input/output with checked exceptions.
 */
public class CourseManager {

    /** Recommended maximum credit units for a semester; used for a load warning. */
    public static final int MAX_UNITS = 24;

    /** The internal store. An ArrayList grows as courses are added. */
    private final List<Course> courses = new ArrayList<>();

    /**
     * Add a course, rejecting a duplicate course code.
     *
     * @throws InvalidCourseException if a course with the same code already exists.
     */
    public void addCourse(Course course) throws InvalidCourseException {
        if (searchByCode(course.getCode()) != null) {
            throw new InvalidCourseException(
                "A course with code " + course.getCode() + " already exists.");
        }
        courses.add(course);
    }

    /**
     * Replace the course identified by {@code oldCode} with {@code updated}.
     *
     * @throws InvalidCourseException if the original course is gone, or the new
     *                                code clashes with a different existing course.
     */
    public void updateCourse(String oldCode, Course updated) throws InvalidCourseException {
        int index = indexOfCode(oldCode);
        if (index < 0) {
            throw new InvalidCourseException("Course " + oldCode + " no longer exists.");
        }
        // If the code changed, make sure no OTHER course already uses the new one.
        if (!updated.getCode().equals(oldCode) && searchByCode(updated.getCode()) != null) {
            throw new InvalidCourseException(
                "A course with code " + updated.getCode() + " already exists.");
        }
        courses.set(index, updated);
    }

    /** Remove the course with the given code. @return true if one was removed. */
    public boolean removeByCode(String code) {
        Course existing = searchByCode(code);
        if (existing != null) {
            courses.remove(existing);
            return true;
        }
        return false;
    }

    /** @return a copy of the course list so callers can iterate it safely. */
    public List<Course> getAllCourses() {
        return new ArrayList<>(courses);
    }

    public int getCount() {
        return courses.size();
    }

    public void clear() {
        courses.clear();
    }

    /** @return true when the total units exceed the recommended maximum. */
    public boolean isOverloaded() {
        return computeTotalUnits() > MAX_UNITS;
    }

    /** Index of the course with {@code code}, or -1 if none. Uses iteration. */
    private int indexOfCode(String code) {
        if (code == null) {
            return -1;
        }
        String target = code.trim().toUpperCase();
        for (int i = 0; i < courses.size(); i++) {   // iteration
            if (courses.get(i).getCode().equals(target)) {
                return i;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------
    // RECURSION #1 — search for a course by its code.
    // ------------------------------------------------------------------

    /**
     * Search for a course by code (case-insensitive). Public entry point that
     * kicks off the recursion at index 0.
     *
     * @return the matching Course, or {@code null} if none is found.
     */
    public Course searchByCode(String code) {
        if (code == null) {
            return null;
        }
        return searchByCode(code.trim().toUpperCase(), 0);
    }

    /**
     * Recursive helper: inspect the course at {@code index}, otherwise recurse
     * on the rest of the list.
     */
    private Course searchByCode(String code, int index) {
        if (index >= courses.size()) {            // base case: reached the end
            return null;
        }
        Course current = courses.get(index);
        if (current.getCode().equals(code)) {     // base case: found a match
            return current;
        }
        return searchByCode(code, index + 1);     // recursive step
    }

    // ------------------------------------------------------------------
    // RECURSION #2 — compute the total number of credit units.
    // ------------------------------------------------------------------

    /** Public entry point for the recursive total. */
    public int computeTotalUnits() {
        return computeTotalUnits(0);
    }

    /**
     * Recursive helper: unit of the course at {@code index} plus the total of
     * all the courses that follow it.
     */
    private int computeTotalUnits(int index) {
        if (index >= courses.size()) {            // base case: nothing left
            return 0;
        }
        return courses.get(index).getUnit() + computeTotalUnits(index + 1);
    }

    // ------------------------------------------------------------------
    // RECURSION #3 — weighted grade points, used by the GPA.
    // ------------------------------------------------------------------

    /**
     * Grade Point Average on a 5.0 scale, weighted by credit units:
     * GPA = (sum of gradePoint x unit) / (sum of units).
     *
     * @return the GPA, or 0.0 when there are no courses.
     */
    public double computeGPA() {
        int totalUnits = computeTotalUnits();
        if (totalUnits == 0) {
            return 0.0;
        }
        return (double) computeWeightedPoints(0) / totalUnits;
    }

    /**
     * Recursive helper: (gradePoint x unit) for the course at {@code index} plus
     * the weighted points of all the courses that follow it.
     */
    private int computeWeightedPoints(int index) {
        if (index >= courses.size()) {            // base case
            return 0;
        }
        Course c = courses.get(index);
        return c.getGrade().getPoints() * c.getUnit() + computeWeightedPoints(index + 1);
    }

    // ------------------------------------------------------------------
    // SEMESTERS, CGPA and grade distribution
    // ------------------------------------------------------------------

    /** The Cumulative GPA is simply the GPA across every course recorded. */
    public double computeCGPA() {
        return computeGPA();
    }

    /** The degree class the current CGPA earns. */
    public DegreeClass getDegreeClass() {
        return DegreeClass.classify(computeCGPA());
    }

    /** @return the distinct semester labels, in the order they first appear. */
    public List<String> getSemesters() {
        List<String> result = new ArrayList<>();
        for (Course c : courses) {                 // iteration
            if (!result.contains(c.getSemester())) {
                result.add(c.getSemester());
            }
        }
        return result;
    }

    /** @return the courses belonging to one semester. */
    public List<Course> getCoursesInSemester(String semester) {
        List<Course> result = new ArrayList<>();
        for (Course c : courses) {                 // iteration
            if (c.getSemester().equals(semester)) {
                result.add(c);
            }
        }
        return result;
    }

    /** Total credit units taken in one semester. */
    public int computeUnitsForSemester(String semester) {
        int total = 0;
        for (Course c : courses) {                 // iteration
            if (c.getSemester().equals(semester)) {
                total += c.getUnit();
            }
        }
        return total;
    }

    /** GPA (5.0 scale) for a single semester, weighted by units. */
    public double computeGPAForSemester(String semester) {
        int units = 0;
        int points = 0;
        for (Course c : courses) {                 // iteration
            if (c.getSemester().equals(semester)) {
                units += c.getUnit();
                points += c.getGrade().getPoints() * c.getUnit();
            }
        }
        return units == 0 ? 0.0 : (double) points / units;
    }

    /** @return how many courses carry each grade (every grade present as a key). */
    public Map<Grade, Integer> gradeDistribution() {
        Map<Grade, Integer> distribution = new LinkedHashMap<>();
        for (Grade g : Grade.values()) {
            distribution.put(g, 0);
        }
        for (Course c : courses) {                 // iteration
            distribution.put(c.getGrade(), distribution.get(c.getGrade()) + 1);
        }
        return distribution;
    }

    // ------------------------------------------------------------------
    // FILE INPUT / OUTPUT
    // ------------------------------------------------------------------

    /**
     * Save every course to {@code fileName}, one course per line. Uses iteration.
     *
     * @throws IOException if the file cannot be written.
     */
    public void saveToFile(String fileName) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(fileName))) {
            for (Course course : courses) {        // iteration
                writer.write(course.toDataLine());
                writer.newLine();
            }
        }
    }

    /**
     * Load courses from {@code fileName}, replacing the current list. Blank lines
     * are ignored; malformed or duplicate lines are skipped and counted so a bad
     * file never crashes the program.
     *
     * @return the number of lines that were skipped.
     * @throws IOException if the file cannot be read.
     */
    public int loadFromFile(String fileName) throws IOException {
        List<Course> loaded = new ArrayList<>();
        int skipped = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(fileName))) {
            String line;
            while ((line = reader.readLine()) != null) {   // iteration
                if (line.trim().isEmpty()) {
                    continue;
                }
                try {
                    Course course = Course.fromDataLine(line);
                    if (containsCode(loaded, course.getCode())) {
                        skipped++;                          // duplicate in file
                    } else {
                        loaded.add(course);
                    }
                } catch (InvalidCourseException e) {
                    skipped++;                              // tolerate bad lines
                }
            }
        }
        courses.clear();
        courses.addAll(loaded);
        return skipped;
    }

    /**
     * Export the course list to a spreadsheet-friendly CSV file (with a header
     * row and proper quoting). Uses iteration.
     *
     * @throws IOException if the file cannot be written.
     */
    public void exportToCsv(String fileName) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(fileName))) {
            writer.write("Code,Title,Unit,Grade,GradePoint,Semester");
            writer.newLine();
            for (Course c : courses) {              // iteration
                writer.write(csv(c.getCode()) + "," + csv(c.getTitle()) + ","
                    + c.getUnit() + "," + c.getGrade().name() + "," + c.getGrade().getPoints()
                    + "," + csv(c.getSemester()));
                writer.newLine();
            }
        }
    }

    /**
     * Write a formatted HTML transcript: a summary (courses, units, CGPA, degree
     * class) followed by a per-semester breakdown with each semester's GPA.
     *
     * @throws IOException if the file cannot be written.
     */
    public void exportTranscriptToHtml(String fileName) throws IOException {
        double cgpa = computeCGPA();
        try (BufferedWriter w = new BufferedWriter(new FileWriter(fileName))) {
            w.write("<!DOCTYPE html><html><head><meta charset=\"utf-8\">");
            w.write("<title>Academic Transcript</title><style>");
            w.write("body{font-family:Arial,Helvetica,sans-serif;margin:24px;color:#222;}");
            w.write("table{border-collapse:collapse;width:100%;margin:8px 0 4px;}");
            w.write("th,td{border:1px solid #ccc;padding:6px 10px;text-align:left;}");
            w.write("th{background:#f0f0f0;} h1{margin-bottom:4px;} h2{margin-top:24px;}");
            w.write(".summary{font-size:1.05em;} .sem-gpa{font-weight:bold;margin:2px 0 12px;}");
            w.write("</style></head><body>");
            w.write("<h1>Academic Transcript</h1>");
            w.write("<p class=\"summary\">Total courses: " + getCount()
                + " &nbsp;&bull;&nbsp; Total units: " + computeTotalUnits() + "<br>");
            w.write(String.format("Cumulative GPA (CGPA): <b>%.2f</b> / 5.00 "
                + "&nbsp;&bull;&nbsp; Class of degree: <b>%s</b></p>",
                cgpa, DegreeClass.classify(cgpa).getLabel()));
            for (String semester : getSemesters()) {             // iteration
                w.write("<h2>" + escapeHtml(semester) + "</h2>");
                w.write("<table><tr><th>Code</th><th>Title</th><th>Unit</th><th>Grade</th></tr>");
                for (Course c : getCoursesInSemester(semester)) {
                    w.write("<tr><td>" + escapeHtml(c.getCode()) + "</td><td>"
                        + escapeHtml(c.getTitle()) + "</td><td>" + c.getUnit()
                        + "</td><td>" + c.getGrade().name() + "</td></tr>");
                }
                w.write("</table>");
                w.write(String.format("<p class=\"sem-gpa\">Semester units: %d &nbsp;&bull;&nbsp; "
                    + "Semester GPA: %.2f</p>",
                    computeUnitsForSemester(semester), computeGPAForSemester(semester)));
            }
            w.write("</body></html>");
        }
    }

    /** Escape the five characters that matter for safe HTML text. */
    private String escapeHtml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&#39;");
    }

    /** Quote a CSV field if it contains a comma, quote or newline. */
    private String csv(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    /**
     * Import courses from a CSV file, merging them into the current list. The
     * first line must be a header; columns are matched by name (case-insensitive)
     * so the order does not matter, and a "GradePoint" column is ignored. Rows
     * that fail validation are skipped as invalid, and rows whose code already
     * exists are skipped as duplicates.
     *
     * @return a summary of how many rows were imported / skipped.
     * @throws IOException if the file cannot be read, is empty, or is missing a
     *                     required column.
     */
    public ImportResult importFromCsv(String fileName) throws IOException {
        int imported = 0;
        int duplicates = 0;
        int invalid = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(fileName))) {
            String headerLine = reader.readLine();
            if (headerLine == null || headerLine.trim().isEmpty()) {
                throw new IOException("The CSV file is empty.");
            }
            if (headerLine.startsWith("﻿")) {      // strip a UTF-8 byte-order mark
                headerLine = headerLine.substring(1);
            }
            Map<String, Integer> columns = mapHeader(parseCsvLine(headerLine));
            for (String required : new String[] {"code", "title", "unit", "grade", "semester"}) {
                if (!columns.containsKey(required)) {
                    throw new IOException("CSV is missing a required '" + required
                        + "' column. Expected columns: Code, Title, Unit, Grade, Semester.");
                }
            }
            String line;
            while ((line = reader.readLine()) != null) {   // iteration
                if (line.trim().isEmpty()) {
                    continue;
                }
                List<String> fields = parseCsvLine(line);
                try {
                    int unit;
                    try {
                        unit = Integer.parseInt(field(fields, columns.get("unit")).trim());
                    } catch (NumberFormatException e) {
                        invalid++;
                        continue;
                    }
                    Grade grade;
                    try {
                        grade = Grade.valueOf(field(fields, columns.get("grade")).trim().toUpperCase());
                    } catch (IllegalArgumentException e) {
                        invalid++;
                        continue;
                    }
                    Course course = new Course(
                        field(fields, columns.get("code")),
                        field(fields, columns.get("title")),
                        unit, grade,
                        field(fields, columns.get("semester")));
                    if (searchByCode(course.getCode()) != null) {
                        duplicates++;                       // already in the list
                    } else {
                        courses.add(course);
                        imported++;
                    }
                } catch (InvalidCourseException e) {
                    invalid++;                              // tolerate bad rows
                }
            }
        }
        return new ImportResult(imported, duplicates, invalid);
    }

    /** Safely read a field by index, returning "" if the row is short. */
    private String field(List<String> fields, int index) {
        return index >= 0 && index < fields.size() ? fields.get(index) : "";
    }

    /** Map recognised header names to their column index (case-insensitive). */
    private Map<String, Integer> mapHeader(List<String> header) {
        Map<String, Integer> columns = new LinkedHashMap<>();
        for (int i = 0; i < header.size(); i++) {
            String name = header.get(i).trim().toLowerCase();
            String key;
            switch (name) {
                case "code": case "course code": case "coursecode": key = "code"; break;
                case "title": case "course title": key = "title"; break;
                case "unit": case "units": case "credit": case "credits": key = "unit"; break;
                case "grade": key = "grade"; break;
                case "semester": key = "semester"; break;
                default: key = null;
            }
            if (key != null && !columns.containsKey(key)) {
                columns.put(key, i);
            }
        }
        return columns;
    }

    /**
     * Split one CSV line into fields, honouring double-quoted values (in which a
     * comma is literal and {@code ""} is an escaped quote).
     */
    private List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');    // escaped quote
                        i++;
                    } else {
                        inQuotes = false;       // closing quote
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields;
    }

    /** Helper: does {@code list} already contain a course with this code? */
    private boolean containsCode(List<Course> list, String code) {
        for (Course c : list) {                    // iteration
            if (c.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
