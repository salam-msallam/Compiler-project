import com.compiler.antlr.java.JavaSpringLexer;
import com.compiler.antlr.java.JavaSpringParser;
import com.compiler.ast.ProgramNode;
import com.compiler.ast.java.CompilationUnitNode;
import com.compiler.printer.ASTPrinter;
import com.compiler.visitor.JavaSpringAstBuilder;
import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.tree.ParseTree;

import java.nio.file.Files;
import java.nio.file.Path;

public class TestJavaCore {
    public static void main(String[] args) throws Exception {
        // 1. Read Test File
        Path filePath = Path.of("src/test/resources/java/ProductController.java");
        String code = Files.readString(filePath);

        // 2. Lexer
        CharStream input = CharStreams.fromString(code);
        JavaSpringLexer lexer = new JavaSpringLexer(input);
        CommonTokenStream tokens = new CommonTokenStream(lexer);
        tokens.fill();

        System.out.println("Total Tokens Extracted: " + tokens.size());

        // 3. Parser
        JavaSpringParser parser = new JavaSpringParser(tokens);
        ParseTree tree = parser.compilationUnit();

        // 4. File Result
        if (parser.getNumberOfSyntaxErrors() == 0) {
            System.out.println("✅ Integration Test Passed! 0 Syntax Errors.");
            System.out.println("\n--- Parse Tree ---");
            System.out.println(tree.toStringTree(parser));

            // 5. Build the Java/Spring AST, attach it under ProgramNode and print it.
            JavaSpringAstBuilder builder =
                    new JavaSpringAstBuilder(filePath.getFileName().toString());
            CompilationUnitNode compilationUnit =
                    builder.build((JavaSpringParser.CompilationUnitContext) tree);

            ProgramNode program = new ProgramNode("compiler-project");
            program.addChild(compilationUnit);

            System.out.println("\n--- AST ---");
            new ASTPrinter().print(program);
        } else {
            System.out.println("❌ Test Failed with " + parser.getNumberOfSyntaxErrors() + " syntax errors.");
        }
    }
}
