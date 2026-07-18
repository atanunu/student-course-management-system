# Student Course Management System (COS201)

A desktop application that lets a student record and manage the courses they are
taking for the semester. It is written in **Java** with a **JavaFX** graphical
interface.

## Features
- **Add Course** – enter a course code, title, unit, grade and semester.
- **View / Filter / Sort** – every course is shown in a table; click a column
  header to sort, or type in the Filter box to narrow by code, title or semester.
- **Search by Code** – find a course using its code.
- **Edit / Delete** – change or remove the selected course.
- **Compute Total Units** and **Compute GPA / CGPA** (weighted, on a 5.0 scale).
- **Transcript** – a per-semester GPA breakdown, cumulative CGPA, **degree
  class** (First Class, Second Upper, ...) and a **grade-distribution pie chart**;
  exportable as **HTML**.
- **Save / Load** – store the list in `courses.txt` (Save As and Load pick any
  file); the list is also loaded automatically on start-up.
- **Export to CSV** / **Import from CSV** – a spreadsheet-friendly export, and a
  CSV import that merges rows into the list (columns matched by header name;
  invalid and duplicate rows are skipped and reported).
- Warns about **unsaved changes** on exit, and about an over-heavy **credit load**.

## Requirements
- A JDK that includes JavaFX. This project was built and tested with
  **BellSoft Liberica JDK 21 "Full"** (the "Full" build bundles JavaFX, so no
  extra JavaFX SDK or `--module-path` configuration is needed).

  Install it with winget:
  ```
  winget install --id BellSoft.LibericaJDK.21.Full -e
  ```

## Compile
```
compile.bat
```
(equivalently: `javac -d out source-code\*.java`)

## Run
```
run.bat
```
(equivalently: `java -cp out Main`)

The program reads and writes `courses.txt` in the current folder. A sample
`courses.txt` is included and is loaded automatically when the app starts.

## Test
```
test.bat
```
Runs `tests\CourseManagerTest` — a self-contained suite (no external libraries)
covering add/edit/delete, recursion, GPA, validation and file round-trips.

## Data format
Each course is stored on one line as `CODE|Title|Unit|Grade|Semester`, e.g.
```
COS201|Introduction to Programming II|3|A|2023/2024 First Semester
```
Grades are `A`–`F` (grade points 5 down to 0).

## Project layout
```
source-code/   Java source files
tests/         CourseManagerTest.java
screenshot/    screenshots of the running program (main window + transcript)
reports/       short project report
courses.txt    saved course list (sample data included)
```

## Source files
| File | Responsibility |
|------|----------------|
| `Course.java` | Model of a single course (validation + serialization). |
| `Grade.java` | Letter grades A–F mapped to grade points (5.0 scale). |
| `DegreeClass.java` | CGPA bands mapped to degree classes (First Class, ...). |
| `InvalidCourseException.java` | Custom exception for invalid/duplicate input. |
| `ImportResult.java` | Summary of a CSV import (imported / duplicate / invalid counts). |
| `CourseManager.java` | Stores courses; add / edit / delete / search / total / GPA / CGPA / save / load / import / export. |
| `CourseManagerApp.java` | The JavaFX user interface (incl. the transcript window). |
| `Main.java` | Program entry point that launches the interface. |
