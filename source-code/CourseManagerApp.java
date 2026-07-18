import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.Optional;

/**
 * CourseManagerApp.java
 *
 * The JavaFX graphical interface for the Student Course Management System.
 *
 * Layout:
 *   - A MenuBar (File / Actions) — the "menu selection" requirement.
 *   - An input form (Code, Title, Unit, Grade, Semester) that doubles as an edit form.
 *   - A Filter box and a sortable TableView that displays every course clearly.
 *   - An action bar (Search, Total Units, GPA, Transcript, Save, Load) and a
 *     status line showing the live total units and CGPA with the degree class.
 *   - A separate Transcript window with a per-semester summary and a grade chart.
 *
 * All data operations are delegated to {@link CourseManager}; this class only
 * builds the interface and reacts to button / menu events.
 */
public class CourseManagerApp extends Application {

    /** Default data file used for Save / Load, in the current working directory. */
    private static final String DEFAULT_FILE = "courses.txt";

    private final CourseManager manager = new CourseManager();
    private final ObservableList<Course> masterData = FXCollections.observableArrayList();
    private FilteredList<Course> filteredData;

    private Stage primaryStage;
    private String currentFile = DEFAULT_FILE;
    private String editingCode = null;   // non-null while editing an existing course
    private boolean dirty = false;       // unsaved changes?

    private TextField codeField;
    private TextField titleField;
    private TextField unitField;
    private ComboBox<Grade> gradeCombo;
    private ComboBox<String> semesterCombo;
    private TextField filterField;
    private TextField searchField;
    private TableView<Course> table;
    private Button addOrUpdateButton;
    private Button cancelEditButton;
    private Label statusLabel;
    private Label totalLabel;
    private Label cgpaLabel;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        stage.setTitle("Student Course Management System");

        BorderPane root = new BorderPane();
        root.setTop(buildTopSection());
        root.setCenter(buildCenterSection());
        root.setBottom(buildBottomSection());

        stage.setScene(new Scene(root, 900, 660));
        stage.setOnCloseRequest(e -> {   // intercept the window's X button
            e.consume();
            attemptExit();
        });
        stage.show();

        autoLoadOnStartup();
    }

    // ==================================================================
    // UI construction
    // ==================================================================

    private VBox buildTopSection() {
        MenuBar menuBar = buildMenuBar();

        Label heading = new Label("Student Course Management System");
        heading.setFont(Font.font("System", FontWeight.BOLD, 18));
        VBox.setMargin(heading, new Insets(10, 10, 0, 10));

        codeField = new TextField();
        codeField.setPromptText("e.g. COS201");
        titleField = new TextField();
        titleField.setPromptText("e.g. Introduction to Programming II");
        unitField = new TextField();
        unitField.setPromptText("e.g. 3");
        gradeCombo = new ComboBox<>(FXCollections.observableArrayList(Grade.values()));
        gradeCombo.setPromptText("Grade");
        semesterCombo = new ComboBox<>();
        semesterCombo.setEditable(true);   // pick an existing semester or type a new one
        semesterCombo.setPromptText("e.g. 2023/2024 First Semester");
        semesterCombo.setMaxWidth(Double.MAX_VALUE);

        addOrUpdateButton = new Button("Add Course");
        addOrUpdateButton.setDefaultButton(true);
        addOrUpdateButton.setOnAction(e -> handleAddOrUpdate());

        cancelEditButton = new Button("Cancel");
        cancelEditButton.setOnAction(e -> {
            exitEditMode();
            clearForm();
            setStatus("Edit cancelled.");
        });
        cancelEditButton.setVisible(false);
        cancelEditButton.setManaged(false);

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(8);
        form.setPadding(new Insets(10));
        form.add(new Label("Course Code:"), 0, 0);
        form.add(codeField, 1, 0);
        form.add(new Label("Course Title:"), 0, 1);
        form.add(titleField, 1, 1);
        form.add(new Label("Unit:"), 0, 2);
        form.add(unitField, 1, 2);
        form.add(new Label("Grade:"), 0, 3);
        form.add(gradeCombo, 1, 3);
        form.add(new Label("Semester:"), 0, 4);
        form.add(semesterCombo, 1, 4);
        form.add(new HBox(8, addOrUpdateButton, cancelEditButton), 1, 5);
        GridPane.setHgrow(titleField, Priority.ALWAYS);

        return new VBox(menuBar, heading, form);
    }

    private MenuBar buildMenuBar() {
        Menu fileMenu = new Menu("File");
        fileMenu.getItems().addAll(
            menuItem("Save", e -> handleSave()),
            menuItem("Save As...", e -> handleSaveAs()),
            menuItem("Load...", e -> handleLoad()),
            menuItem("Import from CSV...", e -> handleImportCsv()),
            menuItem("Export to CSV...", e -> handleExportCsv()),
            menuItem("Export Transcript (HTML)...", e -> handleExportTranscriptHtml()),
            new SeparatorMenuItem(),
            menuItem("Exit", e -> attemptExit()));

        Menu actionsMenu = new Menu("Actions");
        actionsMenu.getItems().addAll(
            menuItem("Add Course", e -> handleAddOrUpdate()),
            menuItem("Search by Code", e -> {
                TextInputDialog dialog = new TextInputDialog();
                dialog.setTitle("Search Course");
                dialog.setHeaderText(null);
                dialog.setContentText("Enter course code:");
                dialog.showAndWait().ifPresent(this::performSearch);
            }),
            menuItem("Compute Total Units", e -> handleTotal()),
            menuItem("Compute GPA", e -> handleGpa()),
            menuItem("View Transcript", e -> showTranscriptWindow()),
            new SeparatorMenuItem(),
            menuItem("Edit Selected", e -> handleEditSelected()),
            menuItem("Delete Selected", e -> handleDeleteSelected()),
            new SeparatorMenuItem(),
            menuItem("Clear All", e -> handleClear()));

        return new MenuBar(fileMenu, actionsMenu);
    }

    private MenuItem menuItem(String text, javafx.event.EventHandler<javafx.event.ActionEvent> handler) {
        MenuItem item = new MenuItem(text);
        item.setOnAction(handler);
        return item;
    }

    private VBox buildCenterSection() {
        filterField = new TextField();
        filterField.setPromptText("Filter by code, title or semester");
        HBox.setHgrow(filterField, Priority.ALWAYS);
        filterField.textProperty().addListener((obs, oldV, newV) -> applyFilter());

        Button editButton = new Button("Edit Selected");
        editButton.setOnAction(e -> handleEditSelected());
        Button deleteButton = new Button("Delete Selected");
        deleteButton.setOnAction(e -> handleDeleteSelected());

        HBox toolbar = new HBox(8, new Label("Filter:"), filterField, editButton, deleteButton);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(0, 10, 8, 10));

        VBox box = new VBox(toolbar, buildTable());
        VBox.setVgrow(box.getChildren().get(1), Priority.ALWAYS);
        return box;
    }

    private TableView<Course> buildTable() {
        // masterData -> filtered (filter box) -> sorted (column headers) -> table
        filteredData = new FilteredList<>(masterData, c -> true);
        SortedList<Course> sortedData = new SortedList<>(filteredData);

        table = new TableView<>();
        table.setItems(sortedData);
        sortedData.comparatorProperty().bind(table.comparatorProperty());
        table.setPlaceholder(new Label("No courses yet. Add a course or load a file."));

        table.getColumns().add(stringColumn("Code", 100, Course::getCode));
        table.getColumns().add(stringColumn("Title", 300, Course::getTitle));

        TableColumn<Course, Integer> unitCol = new TableColumn<>("Unit");
        unitCol.setCellValueFactory(
            d -> new SimpleIntegerProperty(d.getValue().getUnit()).asObject());
        unitCol.setPrefWidth(60);
        table.getColumns().add(unitCol);

        table.getColumns().add(stringColumn("Grade", 60, c -> c.getGrade().name()));
        table.getColumns().add(stringColumn("Semester", 220, Course::getSemester));
        return table;
    }

    /** Small helper to build a text column from a value extractor. */
    private TableColumn<Course, String> stringColumn(
            String title, double width, java.util.function.Function<Course, String> extractor) {
        TableColumn<Course, String> col = new TableColumn<>(title);
        col.setCellValueFactory(d -> new SimpleStringProperty(extractor.apply(d.getValue())));
        col.setPrefWidth(width);
        return col;
    }

    private VBox buildBottomSection() {
        searchField = new TextField();
        searchField.setPromptText("Course code to search");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.setOnAction(e -> performSearch(searchField.getText()));

        Button searchButton = new Button("Search");
        searchButton.setOnAction(e -> performSearch(searchField.getText()));
        Button totalButton = new Button("Total Units");
        totalButton.setOnAction(e -> handleTotal());
        Button gpaButton = new Button("GPA");
        gpaButton.setOnAction(e -> handleGpa());
        Button transcriptButton = new Button("Transcript");
        transcriptButton.setOnAction(e -> showTranscriptWindow());
        Button saveButton = new Button("Save");
        saveButton.setOnAction(e -> handleSave());
        Button loadButton = new Button("Load");
        loadButton.setOnAction(e -> handleLoad());

        HBox actionBar = new HBox(8, new Label("Search:"), searchField,
            searchButton, totalButton, gpaButton, transcriptButton, saveButton, loadButton);
        actionBar.setAlignment(Pos.CENTER_LEFT);
        actionBar.setPadding(new Insets(10));

        totalLabel = new Label("Total Units: 0");
        totalLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        cgpaLabel = new Label("CGPA: 0.00");
        cgpaLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        HBox metrics = new HBox(24, totalLabel, cgpaLabel);
        metrics.setAlignment(Pos.CENTER_LEFT);
        metrics.setPadding(new Insets(0, 10, 2, 10));

        statusLabel = new Label("Ready.");
        VBox.setMargin(statusLabel, new Insets(0, 10, 10, 10));

        return new VBox(actionBar, metrics, statusLabel);
    }

    // ==================================================================
    // Transcript window (per-semester summary + grade chart)
    // ==================================================================

    private void showTranscriptWindow() {
        if (manager.getCount() == 0) {
            showAlert(AlertType.INFORMATION, "Transcript", "Add or load some courses first.");
            return;
        }
        Stage stage = new Stage();
        stage.setTitle("Academic Transcript");
        stage.initOwner(primaryStage);
        stage.setScene(new Scene(buildTranscriptView(), 620, 720));
        stage.show();
    }

    /** Build the transcript content (also used to render the transcript screenshot). */
    Region buildTranscriptView() {
        double cgpa = manager.computeCGPA();

        Label title = new Label("Academic Transcript");
        title.setFont(Font.font("System", FontWeight.BOLD, 20));

        Label summary = new Label(String.format(
            "Total courses: %d      Total units: %d%nCGPA: %.2f / 5.00      Class: %s",
            manager.getCount(), manager.computeTotalUnits(), cgpa,
            DegreeClass.classify(cgpa).getLabel()));
        summary.setFont(Font.font("System", 14));

        GridPane grid = new GridPane();
        grid.setHgap(28);
        grid.setVgap(6);
        grid.add(boldLabel("Semester"), 0, 0);
        grid.add(boldLabel("Units"), 1, 0);
        grid.add(boldLabel("GPA"), 2, 0);
        int row = 1;
        for (String semester : manager.getSemesters()) {
            grid.add(new Label(semester), 0, row);
            grid.add(new Label(String.valueOf(manager.computeUnitsForSemester(semester))), 1, row);
            grid.add(new Label(String.format("%.2f", manager.computeGPAForSemester(semester))), 2, row);
            row++;
        }
        grid.add(boldLabel("Cumulative"), 0, row);
        grid.add(boldLabel(String.valueOf(manager.computeTotalUnits())), 1, row);
        grid.add(boldLabel(String.format("%.2f", cgpa)), 2, row);

        PieChart chart = new PieChart();
        chart.setTitle("Grade Distribution");
        chart.setAnimated(false);
        chart.setPrefHeight(300);
        for (Map.Entry<Grade, Integer> entry : manager.gradeDistribution().entrySet()) {
            if (entry.getValue() > 0) {
                chart.getData().add(new PieChart.Data(
                    entry.getKey().name() + " (" + entry.getValue() + ")", entry.getValue()));
            }
        }

        Button exportButton = new Button("Export as HTML...");
        exportButton.setOnAction(e -> handleExportTranscriptHtml());

        VBox content = new VBox(14, title, summary, new Separator(),
            boldLabel("Per-Semester Summary"), grid, new Separator(), chart, exportButton);
        content.setPadding(new Insets(18));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        return scroll;
    }

    private Label boldLabel(String text) {
        Label label = new Label(text);
        label.setFont(Font.font("System", FontWeight.BOLD, 13));
        return label;
    }

    // ==================================================================
    // Event handlers
    // ==================================================================

    private void handleAddOrUpdate() {
        try {
            Course course = buildCourseFromForm();
            if (editingCode == null) {
                manager.addCourse(course);
                setStatus("Added " + course.getCode() + ".");
            } else {
                manager.updateCourse(editingCode, course);
                setStatus("Updated " + course.getCode() + ".");
                exitEditMode();
            }
            markDirty();
            refreshTable();
            clearForm();
            warnIfOverloaded();
        } catch (InvalidCourseException e) {
            showAlert(AlertType.ERROR, "Invalid Input", e.getMessage());
        }
    }

    /** Build a validated Course from the current form values. */
    private Course buildCourseFromForm() throws InvalidCourseException {
        String unitText = unitField.getText() == null ? "" : unitField.getText().trim();
        if (unitText.isEmpty()) {
            throw new InvalidCourseException("Unit must not be empty.");
        }
        int unit;
        try {
            unit = Integer.parseInt(unitText);
        } catch (NumberFormatException e) {
            throw new InvalidCourseException("Unit must be a whole number (e.g. 3).");
        }
        String semester = semesterCombo.getEditor().getText();
        return new Course(codeField.getText(), titleField.getText(), unit,
            gradeCombo.getValue(), semester);
    }

    private void handleEditSelected() {
        Course selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(AlertType.WARNING, "Edit", "Select a course in the table first.");
            return;
        }
        codeField.setText(selected.getCode());
        titleField.setText(selected.getTitle());
        unitField.setText(String.valueOf(selected.getUnit()));
        gradeCombo.setValue(selected.getGrade());
        semesterCombo.getEditor().setText(selected.getSemester());
        editingCode = selected.getCode();
        addOrUpdateButton.setText("Update Course");
        cancelEditButton.setVisible(true);
        cancelEditButton.setManaged(true);
        setStatus("Editing " + selected.getCode() + " - change values, then click Update Course.");
    }

    private void handleDeleteSelected() {
        Course selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(AlertType.WARNING, "Delete", "Select a course in the table to delete.");
            return;
        }
        Alert confirm = new Alert(AlertType.CONFIRMATION,
            "Delete " + selected.getCode() + " - " + selected.getTitle() + "?");
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText(null);
        if (confirm.showAndWait().filter(b -> b == ButtonType.OK).isPresent()) {
            manager.removeByCode(selected.getCode());
            if (selected.getCode().equals(editingCode)) {   // was being edited
                exitEditMode();
                clearForm();
            }
            markDirty();
            refreshTable();
            setStatus("Deleted " + selected.getCode() + ".");
        }
    }

    private void performSearch(String rawCode) {
        if (rawCode == null || rawCode.trim().isEmpty()) {
            showAlert(AlertType.WARNING, "Search", "Please enter a course code to search for.");
            return;
        }
        Course found = manager.searchByCode(rawCode);
        if (found != null) {
            table.getSelectionModel().select(found);
            table.scrollTo(found);
            showAlert(AlertType.INFORMATION, "Course Found", found.toString());
            setStatus("Found " + found.getCode() + ".");
        } else {
            String code = rawCode.trim().toUpperCase();
            showAlert(AlertType.WARNING, "Not Found", "No course found with code " + code + ".");
            setStatus("No match for " + code + ".");
        }
    }

    private void handleTotal() {
        showAlert(AlertType.INFORMATION, "Total Units",
            "You are taking " + manager.getCount() + " course(s) totalling "
                + manager.computeTotalUnits() + " unit(s).");
    }

    private void handleGpa() {
        if (manager.getCount() == 0) {
            showAlert(AlertType.INFORMATION, "GPA", "There are no courses to compute a GPA from.");
            return;
        }
        double cgpa = manager.computeCGPA();
        showAlert(AlertType.INFORMATION, "GPA", String.format(
            "Cumulative GPA across %d course(s): %.2f on a 5.00 scale.%nClass of degree: %s.",
            manager.getCount(), cgpa, DegreeClass.classify(cgpa).getLabel()));
    }

    private void handleSave() {
        try {
            manager.saveToFile(currentFile);
            dirty = false;
            setStatus("Saved to " + new File(currentFile).getName() + ".");
            showAlert(AlertType.INFORMATION, "Saved",
                manager.getCount() + " course(s) saved to " + new File(currentFile).getName() + ".");
        } catch (IOException e) {
            showAlert(AlertType.ERROR, "Save Failed", "Could not save file: " + e.getMessage());
        }
    }

    private void handleSaveAs() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Courses");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text files", "*.txt"));
        chooser.setInitialFileName(new File(currentFile).getName());
        File file = chooser.showSaveDialog(primaryStage);
        if (file == null) {
            return;
        }
        try {
            manager.saveToFile(file.getPath());
            currentFile = file.getPath();
            dirty = false;
            setStatus("Saved to " + file.getName() + ".");
        } catch (IOException e) {
            showAlert(AlertType.ERROR, "Save Failed", "Could not save file: " + e.getMessage());
        }
    }

    private void handleLoad() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Load Courses");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text files", "*.txt"));
        File initial = new File(currentFile).getAbsoluteFile().getParentFile();
        if (initial != null && initial.isDirectory()) {
            chooser.setInitialDirectory(initial);
        }
        File file = chooser.showOpenDialog(primaryStage);
        if (file == null) {
            return;
        }
        loadFile(file.getPath(), true);
    }

    private void handleImportCsv() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Import Courses from CSV");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        File file = chooser.showOpenDialog(primaryStage);
        if (file == null) {
            return;
        }
        try {
            ImportResult result = manager.importFromCsv(file.getPath());
            if (result.getImported() > 0) {
                markDirty();
                refreshTable();
            }
            setStatus(result.summary());
            showAlert(AlertType.INFORMATION, "Import Complete",
                result.summary() + "\n\nImported courses were merged into the current list;"
                    + " review them in the table and Save when ready.");
        } catch (IOException e) {
            showAlert(AlertType.ERROR, "Import Failed", "Could not import CSV: " + e.getMessage());
        }
    }

    private void handleExportCsv() {
        if (manager.getCount() == 0) {
            showAlert(AlertType.INFORMATION, "Export", "There are no courses to export.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export to CSV");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        chooser.setInitialFileName("courses.csv");
        File file = chooser.showSaveDialog(primaryStage);
        if (file == null) {
            return;
        }
        try {
            manager.exportToCsv(file.getPath());
            setStatus("Exported to " + file.getName() + ".");
            showAlert(AlertType.INFORMATION, "Export",
                manager.getCount() + " course(s) exported to " + file.getName() + ".");
        } catch (IOException e) {
            showAlert(AlertType.ERROR, "Export Failed", "Could not export: " + e.getMessage());
        }
    }

    private void handleExportTranscriptHtml() {
        if (manager.getCount() == 0) {
            showAlert(AlertType.INFORMATION, "Export", "There are no courses to export.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Transcript");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("HTML files", "*.html"));
        chooser.setInitialFileName("transcript.html");
        File file = chooser.showSaveDialog(primaryStage);
        if (file == null) {
            return;
        }
        try {
            manager.exportTranscriptToHtml(file.getPath());
            setStatus("Transcript exported to " + file.getName() + ".");
            showAlert(AlertType.INFORMATION, "Export", "Transcript exported to " + file.getName() + ".");
        } catch (IOException e) {
            showAlert(AlertType.ERROR, "Export Failed", "Could not export: " + e.getMessage());
        }
    }

    private void handleClear() {
        if (manager.getCount() == 0) {
            setStatus("Nothing to clear.");
            return;
        }
        Alert confirm = new Alert(AlertType.CONFIRMATION,
            "Remove all " + manager.getCount() + " course(s) from the list?");
        confirm.setTitle("Confirm Clear");
        confirm.setHeaderText(null);
        if (confirm.showAndWait().filter(b -> b == ButtonType.OK).isPresent()) {
            manager.clear();
            exitEditMode();
            clearForm();
            markDirty();
            refreshTable();
            setStatus("List cleared.");
        }
    }

    // ==================================================================
    // Helpers
    // ==================================================================

    /** Prompt to save unsaved work, then exit (used by Exit menu and the X button). */
    private void attemptExit() {
        if (!dirty) {
            Platform.exit();
            return;
        }
        Alert alert = new Alert(AlertType.CONFIRMATION);
        alert.setTitle("Unsaved Changes");
        alert.setHeaderText(null);
        alert.setContentText("You have unsaved changes. Save before exiting?");
        ButtonType save = new ButtonType("Save");
        ButtonType dontSave = new ButtonType("Don't Save");
        ButtonType cancel = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(save, dontSave, cancel);
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isEmpty() || result.get() == cancel) {
            return;   // stay open
        }
        if (result.get() == save) {
            try {
                manager.saveToFile(currentFile);
            } catch (IOException e) {
                showAlert(AlertType.ERROR, "Save Failed",
                    "Could not save; exit cancelled.\n" + e.getMessage());
                return;
            }
        }
        Platform.exit();
    }

    /** Load the data file automatically on start-up if it exists. */
    private void autoLoadOnStartup() {
        if (new File(currentFile).exists()) {
            loadFile(currentFile, false);
        } else {
            setStatus("Ready. No saved file found yet.");
        }
    }

    /** Shared load routine used by the Load button and start-up auto-load. */
    private void loadFile(String path, boolean announce) {
        try {
            int skipped = manager.loadFromFile(path);
            currentFile = path;
            dirty = false;
            exitEditMode();
            clearForm();
            refreshTable();
            String msg = "Loaded " + manager.getCount() + " course(s) from "
                + new File(path).getName()
                + (skipped > 0 ? " (" + skipped + " line(s) skipped)" : "") + ".";
            setStatus(msg);
            if (announce) {
                showAlert(AlertType.INFORMATION, "Loaded", msg);
            }
        } catch (IOException e) {
            showAlert(AlertType.ERROR, "Load Failed", "Could not read file: " + e.getMessage());
        }
    }

    private void applyFilter() {
        String query = filterField.getText() == null ? "" : filterField.getText().trim().toLowerCase();
        filteredData.setPredicate(course -> query.isEmpty()
            || course.getCode().toLowerCase().contains(query)
            || course.getTitle().toLowerCase().contains(query)
            || course.getSemester().toLowerCase().contains(query));
    }

    /** Refresh the table, the semester options, and the total/CGPA labels. */
    private void refreshTable() {
        masterData.setAll(manager.getAllCourses());
        refreshSemesterOptions();
        totalLabel.setText("Total Units: " + manager.computeTotalUnits());
        double cgpa = manager.computeCGPA();
        if (manager.getCount() == 0) {
            cgpaLabel.setText("CGPA: 0.00");
        } else {
            cgpaLabel.setText(String.format("CGPA: %.2f (%s)",
                cgpa, DegreeClass.classify(cgpa).getLabel()));
        }
    }

    /** Offer the existing semester labels in the combo without losing typed text. */
    private void refreshSemesterOptions() {
        String current = semesterCombo.getEditor().getText();
        semesterCombo.getItems().setAll(manager.getSemesters());
        semesterCombo.getEditor().setText(current);
    }

    private void warnIfOverloaded() {
        if (manager.isOverloaded()) {
            showAlert(AlertType.WARNING, "Credit Load",
                "Total units (" + manager.computeTotalUnits()
                    + ") exceed the recommended maximum of " + CourseManager.MAX_UNITS + ".");
        }
    }

    private void exitEditMode() {
        editingCode = null;
        addOrUpdateButton.setText("Add Course");
        cancelEditButton.setVisible(false);
        cancelEditButton.setManaged(false);
    }

    private void markDirty() {
        dirty = true;
    }

    private void clearForm() {
        codeField.clear();
        titleField.clear();
        unitField.clear();
        gradeCombo.setValue(null);
        semesterCombo.getEditor().clear();
        codeField.requestFocus();
    }

    private void setStatus(String message) {
        statusLabel.setText(message);
    }

    private void showAlert(AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
