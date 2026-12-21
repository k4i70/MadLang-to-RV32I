package madlang;

/**
 * Used as a non-local transfer of control to carry a return value
 * up through the call stack to the call site.
 * Extends RuntimeException with no stack trace for efficiency.
 */
class ReturnException extends RuntimeException {
    final Object value;

    ReturnException(Object value) {
        // Disable stack-trace capture – this is control flow, not an error.
        super(null, null, true, false);
        this.value = value;
    }
}
