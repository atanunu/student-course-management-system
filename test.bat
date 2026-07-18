@echo off
REM Compile the application (if needed) and run the CourseManagerTest suite.

if not exist out\CourseManager.class (
    call compile.bat || exit /b 1
)
javac -cp out -d out tests\CourseManagerTest.java
if %errorlevel% neq 0 (
    echo Test compilation FAILED.
    exit /b %errorlevel%
)
java -cp out CourseManagerTest
