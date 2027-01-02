import com.compiler.analysis.RelationAnalyzer;
import com.compiler.analysis.RelationReport;
import com.compiler.ast.ProgramNode;
import com.compiler.ast.template.TemplateNode;
import com.compiler.printer.ASTPrinter;
import com.compiler.printer.RelationReportPrinter;
import com.compiler.printer.SymbolTablePrinter;
import com.compiler.symbols.SymbolTable;
import com.compiler.symbols.SymbolTableBuilder;
import com.compiler.visitor.CssAstVisitor;
import com.compiler.visitor.JavaSpringAstBuilder;
import com.compiler.visitor.TemplateAnalyzer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Entry point of the compiler. It parses one source file or a whole project folder, then prints
 * the AST, the symbol table and, for a folder, the controller-template relations.
 */
public final class Main {

    private static final int SUCCESS = 0;
    private static final int SOURCE_ERROR = 1;
    private static final int USAGE_OR_IO_ERROR = 2;
    private static final List<String> SUPPORTED = List.of(".css", ".html", ".htm", ".java");

    private final ProgramNode program;
    /** Path under templates/ without the extension, which is how a controller names a view. */
    private final Map<TemplateNode, String> templateNames = new IdentityHashMap<>();
    private final List<String> syntaxErrors = new ArrayList<>();

    private Main(String projectName) {
        program = new ProgramNode(projectName);
    }

    public static void main(String[] args) {
        System.exit(run(args));
    }

    static int run(String[] args) {
        if (args.length != 1) {
            System.err.println("Usage: Main <source-file or project-folder>");
            System.err.println("Supported extensions: " + String.join(", ", SUPPORTED));
            return USAGE_OR_IO_ERROR;
        }

        final Path source;
        try {
            source = Path.of(args[0]).toAbsolutePath().normalize();
        } catch (InvalidPathException exception) {
            System.err.printf("Invalid path: %s%n", exception.getInput());
            return USAGE_OR_IO_ERROR;
        }

        if (!Files.exists(source)) {
            System.err.printf("Source does not exist: %s%n", args[0]);
            return USAGE_OR_IO_ERROR;
        }

        try {
            List<Path> files = sourceFiles(source);
            if (files.isEmpty()) {
                System.err.printf("No supported source file in '%s'. Supported: %s%n",
                        args[0], String.join(", ", SUPPORTED));
                return USAGE_OR_IO_ERROR;
            }
            return new Main(String.valueOf(source.getFileName()))
                    .compile(files, Files.isDirectory(source));
        } catch (IOException | UncheckedIOException | SecurityException exception) {
            System.err.printf("Cannot read '%s': %s%n", args[0], exception.getMessage());
            return USAGE_OR_IO_ERROR;
        }
    }

    private int compile(List<Path> files, boolean wholeProject) throws IOException {
        for (Path file : files) {
            parse(file);
        }
        if (!syntaxErrors.isEmpty()) {
            syntaxErrors.forEach(System.err::println);
            System.err.printf(Locale.ROOT, "Analysis failed with %d syntax error(s).%n",
                    syntaxErrors.size());
            return SOURCE_ERROR;
        }

        printTitle("ABSTRACT SYNTAX TREE");
        new ASTPrinter().print(program);

        SymbolTable table = new SymbolTableBuilder(templateNames::get).build(program);
        printTitle("SYMBOL TABLE");
        new SymbolTablePrinter().print(table);
        boolean valid = table.getErrors().isEmpty();

        // One file alone has no other side to compare with.
        if (wholeProject) {
            RelationReport report = new RelationAnalyzer().analyze(program, table);
            printTitle("CONTROLLER - TEMPLATE RELATIONS");
            new RelationReportPrinter().print(report);
            valid &= !report.hasErrors();
        }

        System.out.printf(Locale.ROOT, "%nAnalyzed %d file(s): %s%n", files.size(),
                valid ? "no errors" : "errors found, see above");
        return valid ? SUCCESS : SOURCE_ERROR;
    }

    /** Adds the AST of one file to the program, or records its syntax errors. */
    private void parse(Path file) throws IOException {
        String name = file.getFileName().toString();
        switch (extensionOf(file)) {
            case ".java" -> {
                JavaSpringAnalyzer.AnalysisResult result = JavaSpringAnalyzer.analyze(file);
                result.errors().forEach(error -> syntaxErrors.add(error.format()));
                if (result.success()) {
                    program.addChild(new JavaSpringAstBuilder(name).build(result.tree()));
                }
            }
            case ".css" -> {
                CssAnalyzer.AnalysisResult result = CssAnalyzer.analyze(file);
                result.errors().forEach(error -> syntaxErrors.add(error.format()));
                if (result.success()) {
                    program.addChild(new CssAstVisitor(name, result.tree().getStart().getInputStream())
                            .visitStylesheet(result.tree()));
                }
            }
            default -> {
                TemplateAnalyzer.AnalysisResult result = TemplateAnalyzer.analyze(file);
                result.errors().forEach(error -> syntaxErrors.add(error.format()));
                result.template().ifPresent(template -> {
                    program.addChild(template);
                    templateNames.put(template, templateName(file));
                });
            }
        }
    }

    /** The file itself, or every supported file of a folder except Maven's build output. */
    private static List<Path> sourceFiles(Path source) throws IOException {
        try (Stream<Path> paths = Files.walk(source)) {
            return paths.filter(Files::isRegularFile)
                    .filter(file -> SUPPORTED.contains(extensionOf(file)))
                    .filter(file -> !source.relativize(file).startsWith("target"))
                    .sorted()
                    .toList();
        }
    }

    /** templates/products/list.html gives products/list. */
    private static String templateName(Path file) {
        String path = file.toString().replace('\\', '/');
        String folder = "/templates/";
        int start = path.lastIndexOf(folder);
        String name = start < 0 ? file.getFileName().toString() : path.substring(start + folder.length());
        return name.substring(0, name.lastIndexOf('.'));
    }

    private static String extensionOf(Path file) {
        String name = String.valueOf(file.getFileName());
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot).toLowerCase(Locale.ROOT);
    }

    private static void printTitle(String title) {
        System.out.printf("%n===== %s =====%n%n", title);
    }
}
