package madlang;

import java.util.HashMap;
import java.util.Map;

class Environment {
  private final Map<String, Object> values = new HashMap<>();
  final Environment enclosing; // null at global scope

  /** Creates a fresh global environment. */
  Environment() {
    this.enclosing = null;
  }

  /** Creates a child environment nested inside {@code enclosing}. */
  Environment(Environment enclosing) {
    this.enclosing = enclosing;
  }

  /**
   * Define a brand-new variable in THIS scope.
   * Always shadows any identically-named binding in an outer scope.
   */
  void define(String name, Object value) {
    values.put(name, value);
  }

  /**
   * Look up a variable by walking outward through enclosing scopes.
   * Returns the value of the first matching binding found.
   * Throws RuntimeError (no location) when the name is unbound.
   * Callers that have a source location should throw their own RuntimeError.
   */
  Object get(String name) {
    if (values.containsKey(name))
      return values.get(name);
    if (enclosing != null)
      return enclosing.get(name);
    // Let callers with a source-position context throw the richer error.
    throw new RuntimeError("undefined variable '" + name + "'");
  }

  /**
   * Assign to an already-declared variable, walking outward to find it.
   * Throws RuntimeError when the name is not bound in any scope.
   */
  void assign(String name, Object value) {
    if (values.containsKey(name)) {
      values.put(name, value);
      return;
    }
    if (enclosing != null) {
      enclosing.assign(name, value);
      return;
    }
    throw new RuntimeError("undefined variable '" + name + "'");
  }

  /** Returns true when this exact scope (not enclosing ones) defines the name. */
  boolean containsLocal(String name) {
    return values.containsKey(name);
  }
}
