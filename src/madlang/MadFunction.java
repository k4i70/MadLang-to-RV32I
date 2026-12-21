package madlang;

/**
 * Represents a MadLang function value at runtime.
 * Captures the AST declaration together with the lexical environment
 * active at the point of definition, enabling proper closure semantics.
 */
record MadFunction(Stmt.Function declaration, Environment closure) {
}
