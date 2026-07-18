@echo off
REM Compile (if needed) and launch the Student Course Management System.

if not exist out\Main.class (
    call compile.bat || exit /b 1
)
java -cp out Main
