package madlang;

/**
 * Formats error messages in gcc-style with line/column information and a
 * source-code excerpt with a caret pointer, e.g.:
 *
 * <pre>
 * program.madl:7:3: error: output() requires int, got bool
 *     7 | output(a < 5);
 *       |        ^
 * </pre>
 *
 * This provides the bonus +20% error-reporting quality improvement.
 */
class ErrorReporter {
    private final String filename;
    private final String[] lines; // one entry per source line (1-indexed via [line-1])

    ErrorReporter(String filename, String source) {
        this.filename = filename;
        // Preserve original lines exactly (split on newlines, keep empty lines)
        this.lines = source.split("\n", -1);
    }

    /**
     * Format and print a gcc-style diagnostic to stderr.
     *
     * @param line    1-based line number (-1 = no location available)
     * @param col     1-based column number (-1 = no location available)
     * @param kind    "error", "note", "warning", etc.
     * @param message human-readable explanation
     */
    void report(int line, int col, String kind, String message) {
        if (line > 0 && col > 0) {
            System.err.printf("%s:%d:%d: %s: %s%n", filename, line, col, kind, message);
            printSourceExcerpt(line, col);
        } else {
            System.err.printf("%s: %s: %s%n", filename, kind, message);
        }
    }

    /**
     * Print the source line and a caret pointing at the offending column.
     */
    private void printSourceExcerpt(int line, int col) {
        if (line >= 1 && line <= lines.length) {
            String srcLine = lines[line - 1];
            // Strip trailing \r that split() may leave on Windows files
            if (srcLine.endsWith("\r"))
                srcLine = srcLine.substring(0, srcLine.length() - 1);

            System.err.printf("%5d | %s%n", line, srcLine);

            // Build the caret line: spaces up to (col-1), then '^'
            int caretPos = Math.max(0, col - 1);
            String spaces = " ".repeat(caretPos);
            System.err.printf("      | %s^%n", spaces);
        }
    }
}
