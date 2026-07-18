@echo off
REM Compile every Java source file into the out\ directory.
REM JavaFX ships inside the Liberica "Full" JDK, so no --module-path is needed.

if not exist out mkdir out
javac -d out source-code\*.java
if %errorlevel% neq 0 (
    echo.
    echo Compilation FAILED.
    exit /b %errorlevel%
)
echo.
echo Compilation successful. Launch the program with run.bat
