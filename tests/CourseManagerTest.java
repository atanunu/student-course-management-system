/**
 * CourseManagerTest.java
 *
 * A small, self-contained test suite for the non-GUI logic (Course, Grade,
 * DegreeClass and CourseManager). It needs no external libraries: compile it
 * against the application classes and run it with `java CourseManagerTest`
 * (see test.bat).
 *
 * Each test method exercises one area; a tiny assertion helper records the
 * results and the program exits non-zero if any test fails.
 */
public class CourseManagerTest {

    private static final String SEM1 = "2023/2024 First Semester";
    private static final String SEM2 = "2023/2024 Second Semester";

    private static int passed = 0;
    private static int failed = 0;

    // ---- tiny assertion helpers -------------------------------------

    private interface ThrowingAction {
        void run() throws Exception;
    }

    private static void assertTrue(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS " + name);
        } else {
            failed++;
            System.out.println("FAIL " + name);
        }
    }

    private static void assertEquals(String name, Object expected, Object actual) {
        assertTrue(name + " (expected " + expected + ", got " + actual + ")",
            expected == null ? actual == null : expected.equals(actual));
    }

    /** Asserts that the action throws InvalidCourseException. */
    private static void assertInvalid(String name, ThrowingAction action) {
        try {
            action.run();
            assertTrue(name + " (no exception thrown)", false);
        } catch (InvalidCourseException e) {
            assertTrue(name, true);
        } catch (Exception e) {
            assertTrue(name + " (wrong exception: " + e.getClass().getSimpleName() + ")", false);
        }
    }

    private static Course course(String code, String title, int unit, Grade grade, String semester)
            throws InvalidCourseException {
        return new Course(code, title, unit, grade, semester);
    }

    // ---- tests ------------------------------------------------------

    static void testAddAndStringProcessing() throws Exception {
        CourseManager m = new CourseManager();
        m.addCourse(course("  cos201 ", "  Programming II  ", 3, Grade.A, SEM1));
        Course c = m.searchByCode("cos201");
        assertEquals("code trimmed + upper-cased", "COS201", c.getCode());
        assertEquals("title trimmed", "Programming II", c.getTitle());
        assertEquals("semester stored", SEM1, c.getSemester());
        assertEquals("count is 1", 1, m.getCount());
    }

    static void testValidationRejectsBadInput() {
        assertInvalid("empty code rejected", () -> course("", "x", 1, Grade.A, SEM1));
        assertInvalid("bad code format rejected", () -> course("C1", "x", 1, Grade.A, SEM1));
        assertInvalid("empty title rejected", () -> course("ABC101", " ", 1, Grade.A, SEM1));
        assertInvalid("pipe in title rejected", () -> course("ABC101", "a|b", 1, Grade.A, SEM1));
        assertInvalid("zero unit rejected", () -> course("ABC101", "x", 0, Grade.A, SEM1));
        assertInvalid("null grade rejected", () -> course("ABC101", "x", 1, null, SEM1));
        assertInvalid("empty semester rejected", () -> course("ABC101", "x", 1, Grade.A, " "));
    }

    static void testDuplicateRejected() throws Exception {
        CourseManager m = new CourseManager();
        m.addCourse(course("COS201", "A", 3, Grade.A, SEM1));
        assertInvalid("duplicate code rejected",
            () -> m.addCourse(course("COS201", "B", 2, Grade.B, SEM2)));
    }

    static void testRecursiveSearch() throws Exception {
        CourseManager m = new CourseManager();
        m.addCourse(course("COS201", "A", 3, Grade.A, SEM1));
        m.addCourse(course("MTH201", "B", 2, Grade.B, SEM1));
        assertTrue("recursive search hit (case-insensitive)", m.searchByCode("mth201") != null);
        assertTrue("recursive search miss returns null", m.searchByCode("ZZZ999") == null);
    }

    static void testRecursiveTotalAndGpa() throws Exception {
        CourseManager m = new CourseManager();
        m.addCourse(course("COS201", "A", 3, Grade.A, SEM1)); // 5 * 3 = 15
        m.addCourse(course("MTH201", "B", 2, Grade.B, SEM1)); // 4 * 2 =  8
        assertEquals("recursive total units", 5, m.computeTotalUnits());
        // GPA = (15 + 8) / 5 = 4.6
        assertTrue("weighted GPA = 4.60", Math.abs(m.computeGPA() - 4.6) < 1e-9);
    }

    static void testUpdate() throws Exception {
        CourseManager m = new CourseManager();
        m.addCourse(course("COS201", "Old", 3, Grade.C, SEM1));
        m.addCourse(course("MTH201", "Maths", 2, Grade.B, SEM1));
        m.updateCourse("COS201", course("COS201", "New", 4, Grade.A, SEM2));
        assertEquals("update changed unit", 4, m.searchByCode("COS201").getUnit());
        assertEquals("update changed grade", Grade.A, m.searchByCode("COS201").getGrade());
        assertEquals("update changed semester", SEM2, m.searchByCode("COS201").getSemester());
        assertInvalid("update onto existing code rejected",
            () -> m.updateCourse("MTH201", course("COS201", "x", 1, Grade.A, SEM1)));
        assertInvalid("update of missing course rejected",
            () -> m.updateCourse("ZZZ999", course("ZZZ999", "x", 1, Grade.A, SEM1)));
    }

    static void testDelete() throws Exception {
        CourseManager m = new CourseManager();
        m.addCourse(course("COS201", "A", 3, Grade.A, SEM1));
        assertTrue("remove existing returns true", m.removeByCode("cos201"));
        assertEquals("count is 0 after delete", 0, m.getCount());
        assertTrue("remove missing returns false", !m.removeByCode("ZZZ999"));
    }

    static void testOverloadRule() throws Exception {
        CourseManager m = new CourseManager();
        m.addCourse(course("AAA101", "A", 13, Grade.A, SEM1));
        m.addCourse(course("BBB101", "B", 12, Grade.A, SEM1)); // 25 > 24
        assertTrue("overloaded above MAX_UNITS", m.isOverloaded());
    }

    static void testSemesterGroupingAndCgpa() throws Exception {
        CourseManager m = new CourseManager();
        m.addCourse(course("COS201", "A", 3, Grade.A, SEM1)); // sem1: 15
        m.addCourse(course("GST201", "B", 2, Grade.A, SEM1)); // sem1: 10  -> 25/5 = 5.00
        m.addCourse(course("PHY202", "C", 3, Grade.C, SEM2)); // sem2: 9
        m.addCourse(course("STA202", "D", 2, Grade.B, SEM2)); // sem2: 8   -> 17/5 = 3.40
        assertEquals("two distinct semesters", 2, m.getSemesters().size());
        assertEquals("semester ordering (first appears first)", SEM1, m.getSemesters().get(0));
        assertEquals("courses in semester 1", 2, m.getCoursesInSemester(SEM1).size());
        assertEquals("units in semester 2", 5, m.computeUnitsForSemester(SEM2));
        assertTrue("semester 1 GPA = 5.00", Math.abs(m.computeGPAForSemester(SEM1) - 5.0) < 1e-9);
        assertTrue("semester 2 GPA = 3.40", Math.abs(m.computeGPAForSemester(SEM2) - 3.4) < 1e-9);
        // CGPA = (25 + 17) / 10 = 4.2
        assertTrue("CGPA = 4.20", Math.abs(m.computeCGPA() - 4.2) < 1e-9);
    }

    static void testDegreeClassification() {
        assertEquals("5.00 -> First Class", DegreeClass.FIRST_CLASS, DegreeClass.classify(5.0));
        assertEquals("4.50 boundary -> First Class", DegreeClass.FIRST_CLASS, DegreeClass.classify(4.50));
        assertEquals("4.31 -> Second Upper", DegreeClass.SECOND_CLASS_UPPER, DegreeClass.classify(4.31));
        assertEquals("3.00 -> Second Lower", DegreeClass.SECOND_CLASS_LOWER, DegreeClass.classify(3.00));
        assertEquals("2.00 -> Third Class", DegreeClass.THIRD_CLASS, DegreeClass.classify(2.00));
        assertEquals("0.50 -> Fail", DegreeClass.FAIL, DegreeClass.classify(0.50));
    }

    static void testGradeDistribution() throws Exception {
        CourseManager m = new CourseManager();
        m.addCourse(course("COS201", "A", 3, Grade.A, SEM1));
        m.addCourse(course("GST201", "B", 2, Grade.A, SEM1));
        m.addCourse(course("PHY202", "C", 3, Grade.C, SEM2));
        java.util.Map<Grade, Integer> dist = m.gradeDistribution();
        assertEquals("two A grades", 2, dist.get(Grade.A));
        assertEquals("one C grade", 1, dist.get(Grade.C));
        assertEquals("zero F grades", 0, dist.get(Grade.F));
    }

    static void testFileRoundTrip() throws Exception {
        CourseManager m = new CourseManager();
        m.addCourse(course("COS201", "Programming", 3, Grade.A, SEM1));
        m.addCourse(course("PHY202", "Physics", 2, Grade.B, SEM2));
        java.io.File tmp = java.io.File.createTempFile("courses_test", ".txt");
        m.saveToFile(tmp.getPath());
        CourseManager loaded = new CourseManager();
        int skipped = loaded.loadFromFile(tmp.getPath());
        assertEquals("round-trip count", 2, loaded.getCount());
        assertEquals("round-trip grade preserved", Grade.A, loaded.searchByCode("COS201").getGrade());
        assertEquals("round-trip semester preserved", SEM2, loaded.searchByCode("PHY202").getSemester());
        assertEquals("round-trip nothing skipped", 0, skipped);
        tmp.delete();
    }

    static void testLoadToleratesBadLines() throws Exception {
        java.io.File bad = java.io.File.createTempFile("courses_bad", ".txt");
        java.nio.file.Files.write(bad.toPath(), java.util.Arrays.asList(
            "AAA101|Good|3|A|" + SEM1,
            "missing fields",                    // too few fields
            "BBB101|Bad Unit|xyz|A|" + SEM1,     // non-numeric unit
            "CCC101|Bad Grade|2|Z|" + SEM1,      // unknown grade
            "AAA101|Duplicate|1|B|" + SEM2,      // duplicate code
            "",                                   // blank line
            "DDD101|Also Good|2|C|" + SEM2
        ));
        CourseManager m = new CourseManager();
        int skipped = m.loadFromFile(bad.getPath());
        assertEquals("bad/duplicate lines skipped", 4, skipped);
        assertEquals("valid lines loaded", 2, m.getCount());
        bad.delete();
    }

    static void testCsvAndHtmlExport() throws Exception {
        CourseManager m = new CourseManager();
        m.addCourse(course("AAA101", "Data, Structures", 3, Grade.A, SEM1)); // comma in title
        m.addCourse(course("BBB202", "Networks", 2, Grade.B, SEM2));

        java.io.File csv = java.io.File.createTempFile("courses_test", ".csv");
        m.exportToCsv(csv.getPath());
        String csvContent = new String(java.nio.file.Files.readAllBytes(csv.toPath()));
        assertTrue("csv has header row", csvContent.startsWith("Code,Title,Unit,Grade,GradePoint,Semester"));
        assertTrue("csv quotes field containing comma", csvContent.contains("\"Data, Structures\""));
        csv.delete();

        java.io.File html = java.io.File.createTempFile("transcript_test", ".html");
        m.exportTranscriptToHtml(html.getPath());
        String htmlContent = new String(java.nio.file.Files.readAllBytes(html.toPath()));
        assertTrue("html has transcript heading", htmlContent.contains("Academic Transcript"));
        assertTrue("html shows both semesters", htmlContent.contains(SEM1) && htmlContent.contains(SEM2));
        assertTrue("html shows degree class", htmlContent.contains("Class of degree"));
        html.delete();
    }

    static void testCsvImportRoundTrip() throws Exception {
        // Export from one manager, import into another -> same courses.
        CourseManager source = new CourseManager();
        source.addCourse(course("COS201", "Data, Structures", 3, Grade.A, SEM1)); // comma in title
        source.addCourse(course("PHY202", "Physics", 2, Grade.B, SEM2));
        java.io.File csv = java.io.File.createTempFile("import_test", ".csv");
        source.exportToCsv(csv.getPath());

        CourseManager target = new CourseManager();
        ImportResult r = target.importFromCsv(csv.getPath());
        assertEquals("imported 2 from our own export", 2, r.getImported());
        assertEquals("no duplicates on round-trip", 0, r.getDuplicates());
        assertEquals("no invalid on round-trip", 0, r.getInvalid());
        assertEquals("comma-in-title preserved", "Data, Structures",
            target.searchByCode("COS201").getTitle());
        csv.delete();
    }

    static void testCsvImportReorderedHeaderAndAliases() throws Exception {
        java.io.File csv = java.io.File.createTempFile("import_hdr", ".csv");
        // Different order + header aliases ("Course Code", "Units"); GradePoint ignored.
        java.nio.file.Files.write(csv.toPath(), java.util.Arrays.asList(
            "Semester,Course Code,Grade,Course Title,Units",
            SEM1 + ",cos201,A,Programming,3"
        ));
        CourseManager m = new CourseManager();
        ImportResult r = m.importFromCsv(csv.getPath());
        assertEquals("mapped by header name regardless of order", 1, r.getImported());
        assertEquals("code normalised on import", "COS201", m.searchByCode("COS201").getCode());
        assertEquals("unit read from 'Units' alias", 3, m.searchByCode("COS201").getUnit());
        csv.delete();
    }

    static void testCsvImportMergesAndSkips() throws Exception {
        CourseManager m = new CourseManager();
        m.addCourse(course("COS201", "Existing", 3, Grade.A, SEM1));
        java.io.File csv = java.io.File.createTempFile("import_merge", ".csv");
        java.nio.file.Files.write(csv.toPath(), java.util.Arrays.asList(
            "Code,Title,Unit,Grade,Semester",
            "MTH201,New Course,2,B," + SEM1,   // imported
            "COS201,Duplicate,3,A," + SEM1,    // duplicate of existing
            "BAD1,Bad Code,2,A," + SEM1,       // invalid code format
            "GST201,Bad Unit,xyz,A," + SEM1,   // non-numeric unit
            "PHY202,Bad Grade,2,Z," + SEM2     // unknown grade
        ));
        ImportResult r = m.importFromCsv(csv.getPath());
        assertEquals("merged one new course", 1, r.getImported());
        assertEquals("one duplicate skipped", 1, r.getDuplicates());
        assertEquals("three invalid skipped", 3, r.getInvalid());
        assertEquals("list now has 2 courses", 2, m.getCount());
        csv.delete();
    }

    static void testCsvImportMissingColumnFails() throws Exception {
        java.io.File csv = java.io.File.createTempFile("import_missing", ".csv");
        java.nio.file.Files.write(csv.toPath(), java.util.Arrays.asList(
            "Code,Title,Unit,Grade",           // no Semester column
            "COS201,Programming,3,A"
        ));
        CourseManager m = new CourseManager();
        boolean failed = false;
        try {
            m.importFromCsv(csv.getPath());
        } catch (java.io.IOException e) {
            failed = e.getMessage().toLowerCase().contains("semester");
        }
        assertTrue("missing required column reported", failed);
        csv.delete();
    }

    public static void main(String[] args) throws Exception {
        testAddAndStringProcessing();
        testValidationRejectsBadInput();
        testDuplicateRejected();
        testRecursiveSearch();
        testRecursiveTotalAndGpa();
        testUpdate();
        testDelete();
        testOverloadRule();
        testSemesterGroupingAndCgpa();
        testDegreeClassification();
        testGradeDistribution();
        testFileRoundTrip();
        testLoadToleratesBadLines();
        testCsvAndHtmlExport();
        testCsvImportRoundTrip();
        testCsvImportReorderedHeaderAndAliases();
        testCsvImportMergesAndSkips();
        testCsvImportMissingColumnFails();

        System.out.println("\n==== " + passed + " passed, " + failed + " failed ====");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
