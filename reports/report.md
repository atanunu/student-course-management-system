# Student Course Management System — Project Report

**Course:** COS201 **Language:** Java (JavaFX) **Deliverable:** Mini desktop application

## What the System Does

The Student Course Management System is a desktop application that helps a
student record and manage the courses they take across semesters. Through a
graphical interface the user can add a course (code, title, unit, grade and
semester), view every course in a sortable, filterable table, search by code,
edit or delete a course, compute the total units, and see the GPA. It also groups
courses by semester to produce a full **academic transcript** — per-semester
GPA, a cumulative CGPA, the resulting degree class, and a grade-distribution
chart — which can be exported. Files can be saved, loaded and exported.

## How Each Major Feature Works

**Add Course** reads the five inputs and builds a `Course`; its constructor
trims text, upper-cases the code, checks it against a regular expression
(`^[A-Z]{2,4}\d{3}$`), rejects empty or pipe-containing titles/semesters, and
rejects a non-positive unit or missing grade. `CourseManager.addCourse` refuses
duplicate codes.

**View, Filter and Sort** use a JavaFX `TableView`; columns are click-sortable
and a live filter box (backed by a `FilteredList`) narrows rows by code, title or
semester. **Edit/Delete** act on the selected row, with Edit loading the course
back into the form.

**Search by Code** finds and highlights a course. **Total Units** and **GPA**
report their results in dialogs and in the status bar, which always shows the
live total and CGPA with the degree class.

**Transcript** opens a window showing a per-semester GPA table, the cumulative
CGPA, the degree class (First Class, Second Upper, etc.) and a `PieChart` of the
grade distribution; it can be exported as a formatted **HTML** file.

**Save / Load / Import / Export** store each course as a
`CODE|Title|Unit|Grade|Semester` line in `courses.txt`; a file chooser supports
Save As, loading other files, CSV export and CSV import (which merges rows,
matching columns by header name and skipping invalid or duplicate rows), and the
file is loaded automatically on start-up. The program warns about unsaved changes
on exit and about an over-heavy credit load.

## Program Design

The code is split into single-responsibility classes. `Course` is the model
(data, validation, serialization); `Grade` and `DegreeClass` are enums mapping
letters to grade points and CGPA bands to degree classes; `CourseManager` owns an
`ArrayList<Course>` — the manageable internal structure — and exposes every
operation; `CourseManagerApp` builds the JavaFX interface; and `Main` launches
it. Keeping the logic apart from the interface lets a separate `CourseManagerTest`
exercise all the logic without a window (52 automated checks). Menu-selection and
decision-making live in the event handlers.

## Where Recursion Was Applied

Recursion appears in three of the manager's operations. `searchByCode` walks the
list by index, checking one course and calling itself on the next until it finds a
match or reaches the end. `computeTotalUnits` returns the current course's unit
plus the recursive total of the rest. `computeWeightedPoints` (used by the GPA and
CGPA) returns `gradePoint × unit` for the current course plus the recursive total
of those following it. Each has a clear base case (an empty tail), so they are
genuine recursive solutions rather than disguised loops.

## Challenges and Error Handling

The main challenge was robustness against bad input and bad files, solved with a
custom checked exception, `InvalidCourseException`, thrown for empty fields,
badly formatted codes, non-positive units, missing grades, empty semesters and
duplicate codes; the interface catches it and shows a clear dialog instead of
crashing. Number parsing is guarded against `NumberFormatException`, unknown
grades are caught, and file errors become readable `IOException` messages. When
loading, blank, malformed or duplicate lines are skipped and counted rather than
aborting the read, so a damaged file still loads.

A second challenge was the toolkit: modern OpenJDK builds no longer bundle
JavaFX, which was resolved by using a JavaFX-inclusive JDK (Liberica "Full" 21)
so the program compiles and runs with no extra configuration. The finished system
meets every requirement — object-oriented design, iteration, recursion, exception
handling, file input/output and a working graphical interface — and adds
semester-aware CGPA reporting on top.
