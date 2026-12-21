package madlang;

/**
 * Thrown by the interpreter for semantic runtime errors.
 * Carries an optional source location so the error reporter can
 * produce gcc-style diagnostics (bonus).
 */
class RuntimeError extends RuntimeException {
    /** 1-based line, or -1 if unknown. */
    final int line;
    /** 1-based column, or -1 if unknown. */
    final int col;

    RuntimeError(String message) {
        super(message);
        this.line = -1;
        this.col = -1;
    }

    RuntimeError(String message, int line, int col) {
        super(message);
        this.line = line;
        this.col = col;
    }
}
