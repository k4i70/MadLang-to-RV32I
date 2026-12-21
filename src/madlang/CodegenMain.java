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

/**
 * Entry point used by the P5 Makefile.
 *
 * Usage:
 * java ... madlang.CodegenMain <input.madl> <output.s>
 */
public final class CodegenMain {

    public static void main(String[] args) {
        if (args.length != 2) {
            System.err.println("usage: madlang.CodegenMain <input.madl> <output.s>");
            System.exit(1);
            return;
        }

        Path inputPath = Path.of(args[0]);
        Path outputPath = Path.of(args[1]);

        String source;
        try {
            source = Files.readString(inputPath);
        } catch (IOException e) {
            System.err.println(inputPath + ": error: cannot open file: " + e.getMessage());
            System.exit(1);
            return;
        }

        AtomicBoolean hadError = new AtomicBoolean(false);

        BaseErrorListener errorListener = new BaseErrorListener() {
            @Override
            public void syntaxError(
                    Recognizer<?, ?> recognizer,
                    Object offendingSymbol,
                    int line,
                    int charPositionInLine,
                    String msg,
                    RecognitionException e) {
                // col is 0-based from ANTLR; convert to 1-based
                System.err.println(inputPath + ":" + line + ":" + (charPositionInLine + 1) + ": error: " + msg);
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

        AstBuilder builder = new AstBuilder();
        @SuppressWarnings("unchecked")
        List<Stmt> statements = (List<Stmt>) builder.visit(tree);

        String asm = new CodeGenerator().generate(statements);

        try {
            Path parent = outputPath.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(outputPath, asm);
        } catch (IOException e) {
            System.err.println(outputPath + ": error: cannot write output file: " + e.getMessage());
            System.exit(1);
        }
    }
}
