package madlang;

import madlang.gen.MadLangLexer;
import madlang.gen.MadLangParser;

import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public final class Main {

  public static void main(String[] args) {
    if (args.length == 0) {
      System.err.println("Error: missing input file.");
      System.err.println("usage: make run FILE=filename.madl");
      System.exit(1);
      return;
    }

    String filename = args[0];
    String source;
    try {
      source = Files.readString(Path.of(filename));
    } catch (IOException e) {
      System.err.println(filename + ": error: cannot open file: " + e.getMessage());
      System.exit(1);
      return;
    }

    // Build the error reporter now (bonus: gcc-style diagnostics)
    ErrorReporter reporter = new ErrorReporter(filename, source);

    // ── 1. Lex & parse ────────────────────────────────────────────────────
    AtomicBoolean hadError = new AtomicBoolean(false);

    BaseErrorListener errorListener = new BaseErrorListener() {
      @Override
      public void syntaxError(Recognizer<?, ?> recognizer,
          Object offendingSymbol,
          int line, int charPositionInLine,
          String msg,
          RecognitionException e) {
        // col is 0-based from ANTLR; convert to 1-based
        reporter.report(line, charPositionInLine + 1, "error", msg);
        hadError.set(true);
      }
    };

    MadLangLexer lexer = new MadLangLexer(CharStreams.fromString(source));
    lexer.removeErrorListeners();
    lexer.addErrorListener(errorListener);

    CommonTokenStream tokens = new CommonTokenStream(lexer);

    MadLangParser parser = new MadLangParser(tokens);
    parser.removeErrorListeners();
    parser.addErrorListener(errorListener);

    MadLangParser.ProgramContext tree = parser.program();

    if (hadError.get()) {
      System.exit(1);
      return;
    }

    // ── 2. Build AST ──────────────────────────────────────────────────────
    AstBuilder builder = new AstBuilder();
    @SuppressWarnings("unchecked")
    List<Stmt> statements = (List<Stmt>) builder.visit(tree);

    // ── 3. Interpret ──────────────────────────────────────────────────────
    Interpreter interpreter = new Interpreter();
    interpreter.setErrorReporter(reporter);
    interpreter.interpret(statements);
  }
}
