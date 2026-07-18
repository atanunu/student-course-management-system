import javafx.application.Application;

/**
 * Main.java
 *
 * Program entry point. It is kept separate from the JavaFX Application subclass
 * (CourseManagerApp) on purpose: launching a class that does NOT itself extend
 * Application avoids the "JavaFX runtime components are missing" message that can
 * appear on some setups, and gives the program a single, clear starting point.
 */
public class Main {

    public static void main(String[] args) {
        Application.launch(CourseManagerApp.class, args);
    }
}
