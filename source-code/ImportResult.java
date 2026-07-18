/**
 * ImportResult.java
 *
 * A small value object summarising the outcome of a CSV import: how many rows
 * were imported, how many were skipped as duplicates of existing courses, and
 * how many were skipped as invalid. Returned by {@link CourseManager#importFromCsv}
 * so the interface can report a clear summary to the user.
 */
public class ImportResult {

    private final int imported;
    private final int duplicates;
    private final int invalid;

    public ImportResult(int imported, int duplicates, int invalid) {
        this.imported = imported;
        this.duplicates = duplicates;
        this.invalid = invalid;
    }

    public int getImported() {
        return imported;
    }

    public int getDuplicates() {
        return duplicates;
    }

    public int getInvalid() {
        return invalid;
    }

    /** Total data rows processed (imported + skipped). */
    public int getTotalRows() {
        return imported + duplicates + invalid;
    }

    /** A human-readable one-line summary for a status message or dialog. */
    public String summary() {
        return "Imported " + imported + " course(s); skipped " + duplicates
            + " duplicate(s) and " + invalid + " invalid row(s).";
    }
}
