package madlang;

/** Simple helper to build readable RV32I assembly text. */
final class MipsEmitter {
    private final StringBuilder sb = new StringBuilder();

    void directive(String text) {
        sb.append(text).append('\n');
    }

    void blankLine() {
        sb.append('\n');
    }

    void label(String name) {
        sb.append(name).append(":\n");
    }

    void instr(String text) {
        sb.append("        ").append(text).append('\n');
    }

    void comment(String text) {
        sb.append("        # ").append(text).append('\n');
    }

    @Override
    public String toString() {
        return sb.toString();
    }
}
