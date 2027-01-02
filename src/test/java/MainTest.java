import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Runs Main like a user does and checks its exit code and its output. */
public final class MainTest {

    private static final String RESOURCES = "src/test/resources/";
    private static int failures;

    public static void main(String[] args) throws Exception {
        check("valid project", 0, RESOURCES + "product-app/valid",
                "ProgramNode(project=valid", "CompilationUnitNode", "TemplateNode", "StylesheetNode",
                "SYMBOL TABLE", "MODEL_ATTRIBUTE", "products/list (line", "[found]",
                "All checked relations are valid", "Analyzed 7 file(s): no errors");
        check("invalid project", 1, RESOURCES + "product-app/invalid",
                "PROBLEMS: 4", "[MISSING_TEMPLATE]", "[MISSING_VARIABLE]", "[UNKNOWN_FIELD]");
        String partial = check("partial project", 1, RESOURCES + "java",
                "Partial results", "ProductController.java", "CompilationUnitNode", "SYMBOL TABLE");
        if (partial.contains("CONTROLLER - TEMPLATE RELATIONS")) {
            failures++;
            System.out.println("FAIL relation analysis ran on a partial AST");
        }

        check("java file", 0, RESOURCES + "java/ProductController.java", "CompilationUnitNode", "SYMBOL TABLE");
        check("html file", 0, RESOURCES + "html-thymeleaf/valid/products.html", "TemplateNode", "SYMBOL TABLE");
        check("css file", 0, RESOURCES + "css/valid/basic.css", "StylesheetNode", "CSS_CLASS");

        check("java syntax error", 1, RESOURCES + "java/invalid/MissingSemicolon.java", "syntax error(s)");
        check("html syntax error", 1, RESOURCES + "html-thymeleaf/invalid/broken-expression.html", "syntax error(s)");
        check("css syntax error", 1, RESOURCES + "css/invalid/missing-colon.css", "syntax error(s)");

        check("missing path", 2, RESOURCES + "nothing-here", "does not exist");
        check("unsupported file", 2, "pom.xml", "No supported source file");
        Path empty = Files.createTempDirectory("empty");
        check("empty folder", 2, empty.toString(), "No supported source file");
        Path css = Files.createFile(empty.resolve("empty.css"));
        check("empty css file", 0, css.toString(), "StylesheetNode");
        Files.delete(css);
        Files.delete(empty);

        System.out.println(failures == 0 ? "All passed" : failures + " failed");
        if (failures > 0) {
            System.exit(1);
        }
    }

    private static String check(String name, int exitCode, String path, String... expectedOutput) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = System.out;
        PrintStream err = System.err;
        int actual;
        try (PrintStream capture = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            System.setErr(capture);
            actual = Main.run(new String[] {path});
        } finally {
            System.setOut(out);
            System.setErr(err);
        }

        String output = bytes.toString(StandardCharsets.UTF_8);
        String problem = actual == exitCode ? "" : " exit code " + actual + " instead of " + exitCode;
        for (String expected : expectedOutput) {
            if (!output.contains(expected)) {
                problem += " missing '" + expected + "'";
            }
        }
        failures += problem.isEmpty() ? 0 : 1;
        System.out.println((problem.isEmpty() ? "PASS " : "FAIL ") + name + problem);
        return output;
    }
}
