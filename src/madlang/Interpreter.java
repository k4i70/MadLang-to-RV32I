package madlang;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Tree-walk interpreter for MadLang.
 *
 * Values are represented as Java objects:
 * MadLang int → Java Integer
 * MadLang bool → Java Boolean
 * MadLang fn → MadFunction record
 */
class Interpreter implements Expr.Visitor<Object>, Stmt.Visitor<Object> {

  /** Global (outermost) scope. */
  private final Environment globals = new Environment();

  /** The scope that is currently active. */
  private Environment environment = globals;

  /** For formatting gcc-style runtime error messages (bonus). */
  private ErrorReporter errorReporter;

  /** Reads integers for input() calls. */
  private final Scanner scanner = new Scanner(System.in);

  Interpreter() {
  }

  /** Called once by Main to attach the bonus error reporter. */
  void setErrorReporter(ErrorReporter reporter) {
    this.errorReporter = reporter;
  }

  // ─────────────────────────────────────────────────────────────────────────
  // Public entry point
  // ─────────────────────────────────────────────────────────────────────────

  /**
   * Execute every top-level statement/declaration, then call main() if it
   * was declared.
   */
  void interpret(List<Stmt> statements) {
    try {
      for (Stmt stmt : statements) {
        execute(stmt);
      }
      // Implicitly call main() if declared at the top level.
      if (globals.containsLocal("main")) {
        Object callee = globals.get("main");
        if (callee instanceof MadFunction) {
          callFunction((MadFunction) callee, List.of(), -1, -1);
        }
      }
    } catch (RuntimeError e) {
      reportRuntimeError(e);
      System.exit(1);
    }
  }

  // ─────────────────────────────────────────────────────────────────────────
  // Statement visitors
  // ─────────────────────────────────────────────────────────────────────────

  @Override
  public Void visitFunctionStmt(Stmt.Function stmt) {
    MadFunction function = new MadFunction(stmt, environment);
    environment.define(stmt.name, function);
    return null;
  }

  @Override
  public Void visitVarStmt(Stmt.Var stmt) {
    Object value;
    if (stmt.initializer != null) {
      value = evaluate(stmt.initializer);
    } else {
      // Default-initialise: int → 0, bool → false
      value = switch (stmt.type) {
        case INT -> 0;
        case BOOL -> false;
      };
    }
    environment.define(stmt.name, value);
    return null;
  }

  @Override
  public Void visitAssignStmt(Stmt.Assign stmt) {
    Object value = evaluate(stmt.value);
    try {
      environment.assign(stmt.name, value);
    } catch (RuntimeError e) {
      // Re-throw with source location from the Assign statement
      throw new RuntimeError(e.getMessage(), stmt.line, stmt.col);
    }
    return null;
  }

  @Override
  public Void visitBlockStmt(Stmt.Block stmt) {
    executeBlock(stmt.statements, new Environment(environment));
    return null;
  }

  @Override
  public Void visitIfStmt(Stmt.If stmt) {
    Object condition = evaluate(stmt.condition);
    checkBool(condition, "if condition", stmt.condition.line, stmt.condition.col);
    if ((Boolean) condition) {
      execute(stmt.thenBranch);
    } else if (stmt.elseBranch != null) {
      execute(stmt.elseBranch);
    }
    return null;
  }

  @Override
  public Void visitWhileStmt(Stmt.While stmt) {
    while (true) {
      Object cond = evaluate(stmt.condition);
      checkBool(cond, "while condition", stmt.condition.line, stmt.condition.col);
      if (!(Boolean) cond)
        break;
      execute(stmt.body);
    }
    return null;
  }

  @Override
  public Void visitReturnStmt(Stmt.Return stmt) {
    Object value = (stmt.value != null) ? evaluate(stmt.value) : null;
    throw new ReturnException(value);
  }

  @Override
  public Void visitExpressionStmt(Stmt.Expression stmt) {
    evaluate(stmt.expression);
    return null;
  }

  // ─────────────────────────────────────────────────────────────────────────
  // Expression visitors
  // ─────────────────────────────────────────────────────────────────────────

  @Override
  public Object visitLiteralExpr(Expr.Literal expr) {
    return expr.value;
  }

  @Override
  public Object visitVariableExpr(Expr.Variable expr) {
    try {
      return environment.get(expr.name);
    } catch (RuntimeError e) {
      throw new RuntimeError(e.getMessage(), expr.line, expr.col);
    }
  }

  @Override
  public Object visitUnaryExpr(Expr.Unary expr) {
    Object right = evaluate(expr.right);
    return switch (expr.operator) {
      case MINUS -> {
        checkInt(right, "unary '-'", expr.line, expr.col);
        yield -(int) right;
      }
      case NOT -> {
        checkBool(right, "unary '!'", expr.line, expr.col);
        yield !(boolean) right;
      }
      default -> throw new RuntimeError(
          "unknown unary operator: " + expr.operator, expr.line, expr.col);
    };
  }

  @Override
  public Object visitBinaryExpr(Expr.Binary expr) {
    // Short-circuit logical operators
    if (expr.operator == Operator.AND) {
      Object left = evaluate(expr.left);
      checkBool(left, "'&&'", expr.left.line, expr.left.col);
      if (!(Boolean) left)
        return false; // short-circuit: right not evaluated
      Object right = evaluate(expr.right);
      checkBool(right, "'&&'", expr.right.line, expr.right.col);
      return (Boolean) right;
    }
    if (expr.operator == Operator.OR) {
      Object left = evaluate(expr.left);
      checkBool(left, "'||'", expr.left.line, expr.left.col);
      if ((Boolean) left)
        return true; // short-circuit: right not evaluated
      Object right = evaluate(expr.right);
      checkBool(right, "'||'", expr.right.line, expr.right.col);
      return (Boolean) right;
    }

    // All other operators: evaluate both sides eagerly
    Object left = evaluate(expr.left);
    Object right = evaluate(expr.right);
    int l = expr.line, c = expr.col;

    return switch (expr.operator) {
      case PLUS -> {
        checkInt(left, "+", l, c);
        checkInt(right, "+", l, c);
        yield (int) left + (int) right;
      }
      case MINUS -> {
        checkInt(left, "-", l, c);
        checkInt(right, "-", l, c);
        yield (int) left - (int) right;
      }
      case MULTIPLY -> {
        checkInt(left, "*", l, c);
        checkInt(right, "*", l, c);
        yield (int) left * (int) right;
      }
      case DIVIDE -> {
        checkInt(left, "/", l, c);
        checkInt(right, "/", l, c);
        if ((int) right == 0)
          throw new RuntimeError("division by zero", l, c);
        yield (int) left / (int) right;
      }
      case MODULO -> {
        checkInt(left, "%", l, c);
        checkInt(right, "%", l, c);
        if ((int) right == 0)
          throw new RuntimeError("modulo by zero", l, c);
        yield (int) left % (int) right;
      }
      case LESS -> {
        checkInt(left, "<", l, c);
        checkInt(right, "<", l, c);
        yield (int) left < (int) right;
      }
      case LESS_EQUAL -> {
        checkInt(left, "<=", l, c);
        checkInt(right, "<=", l, c);
        yield (int) left <= (int) right;
      }
      case GREATER -> {
        checkInt(left, ">", l, c);
        checkInt(right, ">", l, c);
        yield (int) left > (int) right;
      }
      case GREATER_EQUAL -> {
        checkInt(left, ">=", l, c);
        checkInt(right, ">=", l, c);
        yield (int) left >= (int) right;
      }
      case EQUAL -> left.equals(right);
      case NOT_EQUAL -> !left.equals(right);
      default -> throw new RuntimeError("unknown operator: " + expr.operator, l, c);
    };
  }

  @Override
  public Object visitCallExpr(Expr.Call expr) {
    int l = expr.line, c = expr.col;

    // ── Built-in: output(expr) ────────────────────────────────────────────
    if (expr.name.equals("output")) {
      if (expr.arguments.size() != 1)
        throw new RuntimeError("output() expects exactly 1 argument, got "
            + expr.arguments.size(), l, c);
      Object val = evaluate(expr.arguments.get(0));
      if (!(val instanceof Integer))
        throw new RuntimeError(
            "output() requires int, got " + typeName(val), l, c);
      System.out.println(val);
      return null;
    }

    // ── Built-in: input() ─────────────────────────────────────────────────
    if (expr.name.equals("input")) {
      if (!expr.arguments.isEmpty())
        throw new RuntimeError("input() takes no arguments", l, c);
      if (!scanner.hasNextInt())
        throw new RuntimeError("input(): no integer available on stdin", l, c);
      return scanner.nextInt();
    }

    // ── User-defined function ─────────────────────────────────────────────
    Object callee;
    try {
      callee = environment.get(expr.name);
    } catch (RuntimeError e) {
      throw new RuntimeError("undefined function '" + expr.name + "'", l, c);
    }
    if (!(callee instanceof MadFunction fn))
      throw new RuntimeError("'" + expr.name + "' is not a function", l, c);

    List<Stmt.Parameter> params = fn.declaration().params;
    if (expr.arguments.size() != params.size())
      throw new RuntimeError(
          "function '" + expr.name + "' expects " + params.size() +
              " argument(s), got " + expr.arguments.size(),
          l, c);

    // Evaluate arguments left-to-right, bind to parameters
    List<Object> argValues = new ArrayList<>(expr.arguments.size());
    for (Expr arg : expr.arguments) {
      argValues.add(evaluate(arg));
    }
    return callFunction(fn, argValues, l, c);
  }

  // ─────────────────────────────────────────────────────────────────────────
  // Helpers
  // ─────────────────────────────────────────────────────────────────────────

  private Object evaluate(Expr expr) {
    return expr.accept(this);
  }

  private void execute(Stmt stmt) {
    stmt.accept(this);
  }

  /** Execute a list of statements inside a new child environment. */
  void executeBlock(List<Stmt> statements, Environment env) {
    Environment previous = this.environment;
    try {
      this.environment = env;
      for (Stmt stmt : statements) {
        execute(stmt);
      }
    } finally {
      this.environment = previous; // always restore, even on exception
    }
  }

  /**
   * Invoke a MadFunction with already-evaluated arguments.
   * The call environment is a child of the function's closure (lexical scoping).
   */
  private Object callFunction(MadFunction fn, List<Object> argValues, int callLine, int callCol) {
    Environment callEnv = new Environment(fn.closure());
    List<Stmt.Parameter> params = fn.declaration().params;
    for (int i = 0; i < params.size(); i++) {
      callEnv.define(params.get(i).name(), argValues.get(i));
    }
    try {
      executeBlock(fn.declaration().body, callEnv);
    } catch (ReturnException ret) {
      return ret.value;
    }
    return null; // implicit void return
  }

  private void checkInt(Object value, String context, int line, int col) {
    if (!(value instanceof Integer))
      throw new RuntimeError(
          "operator '" + context + "' requires int, got " + typeName(value), line, col);
  }

  private void checkBool(Object value, String context, int line, int col) {
    if (!(value instanceof Boolean))
      throw new RuntimeError(
          "operator '" + context + "' requires bool, got " + typeName(value), line, col);
  }

  private String typeName(Object v) {
    if (v instanceof Integer)
      return "int";
    if (v instanceof Boolean)
      return "bool";
    return v == null ? "null" : v.getClass().getSimpleName();
  }

  /** Print a gcc-style runtime error using the attached ErrorReporter, if any. */
  private void reportRuntimeError(RuntimeError e) {
    if (errorReporter != null) {
      errorReporter.report(e.line, e.col, "error", e.getMessage());
    } else {
      System.err.println("error: " + e.getMessage());
    }
  }
}
