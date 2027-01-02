import com.compiler.analysis.RelationAnalyzer;
import com.compiler.ast.ASTNode;
import com.compiler.ast.ProgramNode;
import com.compiler.printer.ASTPrinter;
import com.compiler.printer.RelationReportPrinter;
import com.compiler.printer.SymbolTablePrinter;
import com.compiler.symbols.SymbolTableBuilder;
import com.compiler.visitor.CssAstVisitor;
import com.compiler.visitor.JavaSpringAstBuilder;
import com.compiler.visitor.TemplateAnalyzer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Unified command-line entry point for all supported source file types. */
public final class Main {

    private static final int SUCCESS = 0;
    private static final int ANALYSIS_ERROR = 1;
    private static final int USAGE_OR_IO_ERROR = 2;
    private static final Set<String> SUPPORTED = Set.of("java", "html", "htm", "css");

    private Main() {
    }

    public static void main(String[] args) {
        System.exit(run(args));
    }

    static int run(String[] args) {
        if (args.length != 1) {
            printUsage();
            return USAGE_OR_IO_ERROR;
        }

        final Path input;
        try {
            input = Path.of(args[0]).toAbsolutePath().normalize();
        } catch (InvalidPathException exception) {
            System.err.printf("Invalid file path: %s%n", exception.getInput());
            return USAGE_OR_IO_ERROR;
        }

        try {
            if (Files.isDirectory(input)) {
                try (var paths = Files.find(input, Integer.MAX_VALUE,
                        (path, attrs) -> attrs.isRegularFile() && SUPPORTED.contains(extensionOf(path)))) {
                    List<Path> files = paths.filter(path -> !isBuildOutput(input.relativize(path)))
                            .sorted().toList();
                    if (files.isEmpty()) {
                        System.err.println("No supported source files in " + input);
                        return USAGE_OR_IO_ERROR;
                    }
                    return analyzeProject(input, files);
                }
            }
            if (!Files.isRegularFile(input)) {
                System.err.printf("Source file or directory does not exist: %s%n", input);
                return USAGE_OR_IO_ERROR;
            }
            String extension = extensionOf(input);
            if (!SUPPORTED.contains(extension)) {
                return unsupportedExtension(input, extension);
            }
            return analyzeProject(input, List.of(input));
        } catch (IOException | UncheckedIOException | SecurityException exception) {
            System.err.printf("Cannot read '%s': %s%n", input, exception.getMessage());
            return USAGE_OR_IO_ERROR;
        }
    }

    private static boolean isBuildOutput(Path relative) {
        for (Path part : relative) {
            if (part.toString().equals("target") || part.toString().equals(".git")) {
                return true;
            }
        }
        return false;
    }

    private static int analyzeProject(Path input, List<Path> files) throws IOException {
        String name = input.getFileName() == null ? input.toString() : input.getFileName().toString();
        ProgramNode program = new ProgramNode(name);
        int failed = 0;
        for (Path file : files) {
            String source = input.equals(file) ? name : input.relativize(file).toString().replace('\\', '/');
            ASTNode node = switch (extensionOf(file)) {
                case "java" -> analyzeJava(file, source);
                case "html", "htm" -> analyzeHtml(file, source);
                case "css" -> analyzeCss(file, source);
                default -> throw new IllegalStateException("Unsupported source: " + file);
            };
            if (node == null) {
                failed++;
            } else {
                program.addChild(node);
            }
        }

        if (failed > 0) {
            System.err.printf(Locale.ROOT, "Failed to parse %d of %d file(s).%n", failed, files.size());
            if (program.getChildren().isEmpty()) {
                return ANALYSIS_ERROR;
            }
            System.err.println("Partial results include only successfully parsed files.");
        }

        System.out.println("===== ABSTRACT SYNTAX TREE =====");
        new ASTPrinter().print(program);
        var symbols = new SymbolTableBuilder(template -> templateName(template.getFileName())).build(program);
        System.out.println("===== SYMBOL TABLE =====");
        new SymbolTablePrinter().print(symbols);
        if (failed > 0) {
            System.err.println("Skipped controller-template analysis because some files failed to parse.");
            return ANALYSIS_ERROR;
        }

        boolean valid = symbols.getErrors().isEmpty();
        if (Files.isDirectory(input)) {
            var report = new RelationAnalyzer().analyze(program, symbols);
            System.out.println("===== CONTROLLER - TEMPLATE RELATIONS =====");
            new RelationReportPrinter().print(report);
            valid &= !report.hasErrors();
        }

        System.out.printf(Locale.ROOT, "%nAnalyzed %d file(s): %s%n", files.size(),
                valid ? "no errors" : "errors found, see above");
        return valid ? SUCCESS : ANALYSIS_ERROR;
    }

    // Spring view names are relative to templates/, e.g. products/list.
    private static String templateName(String source) {
        String path = "/" + source;
        int start = path.lastIndexOf("/templates/");
        String view = start < 0 ? source : path.substring(start + "/templates/".length());
        return view.substring(0, view.lastIndexOf('.'));
    }

    private static ASTNode analyzeCss(Path file, String source) throws IOException {
        CssAnalyzer.AnalysisResult result = CssAnalyzer.analyze(file);
        if (!result.success()) {
            result.errors().forEach(error -> System.err.println(error.format()));
            printFailure("CSS", result.errors().size());
            return null;
        }

        printSuccess("CSS", file);
        var tree = result.tree();
        return new CssAstVisitor(source, tree.getStart().getInputStream()).visitStylesheet(tree);
    }

    private static ASTNode analyzeHtml(Path file, String source) throws IOException {
        var result = TemplateAnalyzer.analyze(file, source);
        if (!result.success()) {
            result.errors().forEach(error -> System.err.println(error.format()));
            printFailure("HTML + Thymeleaf", result.errors().size());
            return null;
        }

        printSuccess("HTML + Thymeleaf", file);
        return result.template().orElseThrow();
    }

    private static ASTNode analyzeJava(Path file, String source) throws IOException {
        JavaSpringAnalyzer.AnalysisResult result = JavaSpringAnalyzer.analyze(file);
        if (!result.success()) {
            result.errors().forEach(error -> System.err.println(error.format()));
            printFailure("Java + Spring", result.errors().size());
            return null;
        }

        printSuccess("Java + Spring", file);
        return new JavaSpringAstBuilder(source).build(result.tree());
    }

    private static String extensionOf(Path file) {
        String name = file.getFileName().toString();
        int lastDot = name.lastIndexOf('.');
        if (lastDot < 0 || lastDot == name.length() - 1) {
            return "";
        }
        return name.substring(lastDot + 1).toLowerCase(Locale.ROOT);
    }

    private static int unsupportedExtension(Path file, String extension) {
        String displayExtension = extension.isEmpty() ? "<none>" : "." + extension;
        System.err.printf(
                "No supported source file at '%s' (extension %s). Supported: .css, .html, .htm, .java%n",
                file,
                displayExtension);
        return USAGE_OR_IO_ERROR;
    }

    private static void printSuccess(String analyzer, Path file) {
        System.out.printf("%s analysis succeeded: %s%n", analyzer, file);
    }

    private static void printFailure(String analyzer, int errorCount) {
        System.err.printf(
                Locale.ROOT,
                "%s analysis failed with %d syntax error(s).%n",
                analyzer,
                errorCount);
    }

    private static void printUsage() {
        System.err.println("Usage: Main <source-file-or-directory>");
        System.err.println("Supported extensions: .css, .html, .htm, .java");
    }
}
