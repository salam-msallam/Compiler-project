package com.compiler.analysis;

import com.compiler.analysis.RelationProblem.Kind;
import com.compiler.antlr.java.JavaSpringLexer;
import com.compiler.antlr.java.JavaSpringParser;
import com.compiler.ast.ProgramNode;
import com.compiler.ast.template.TemplateNode;
import com.compiler.printer.RelationReportPrinter;
import com.compiler.symbols.SymbolTable;
import com.compiler.symbols.SymbolTableBuilder;
import com.compiler.visitor.JavaSpringAstBuilder;
import com.compiler.visitor.TemplateAnalyzer;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Command-line test, like the other tests of the project (there is no JUnit dependency). */
public final class RelationAnalyzerTest {

    private static final Path PROJECTS = Path.of("src/test/resources/product-app");
    private static final String PRODUCT = """
            public class Product {
                private String name;
                private Category category;
                public double getTotal() { return 1.0; }
            }
            """;
    private static final String CATEGORY = "public class Category { private String title; }";

    private interface Test {
        void run() throws Exception;
    }

    public static void main(String[] args) throws Exception {
        Map<String, Test> tests = new TreeMap<>();
        tests.put("valid project", RelationAnalyzerTest::validProject);
        tests.put("invalid project", RelationAnalyzerTest::invalidProject);
        tests.put("routes", RelationAnalyzerTest::routes);
        tests.put("attributes without addAttribute", RelationAnalyzerTest::implicitAttributes);
        tests.put("views that are not templates", RelationAnalyzerTest::otherViews);
        tests.put("nested types and scopes", RelationAnalyzerTest::nestedTypes);
        tests.put("unknown types are not reported", RelationAnalyzerTest::unknownTypes);
        tests.put("selection without th:object", RelationAnalyzerTest::selectionWithoutObject);
        tests.put("each method is checked", RelationAnalyzerTest::everyRouteChecked);
        tests.put("foreign symbol table", RelationAnalyzerTest::foreignSymbolTable);
        tests.put("printing", RelationAnalyzerTest::printing);

        int failures = 0;
        for (Map.Entry<String, Test> test : tests.entrySet()) {
            try {
                test.getValue().run();
                System.out.println("PASS " + test.getKey());
            } catch (Exception | AssertionError failure) {
                failures++;
                System.out.println("FAIL " + test.getKey() + ": " + failure);
            }
        }
        System.out.println((tests.size() - failures) + "/" + tests.size() + " passed");
        if (failures > 0) {
            System.exit(1);
        }
    }

    private static void validProject() throws IOException {
        RelationReport report = analyzeFolder(PROJECTS.resolve("valid"));
        equal(List.of(), report.problems());
        equal(4, report.routes().size());
        equal(List.of("listProducts"),
                report.routesTo("products/list").stream().map(ControllerRoute::method).toList());
        equal(List.of("showAddProductForm", "saveProduct"),
                report.routesTo("products/add").stream().map(ControllerRoute::method).toList());
        equal(List.of("image", "name", "price", "details"),
                report.findTemplate("products/add").orElseThrow().fields());
    }

    private static void invalidProject() throws IOException {
        RelationReport report = analyzeFolder(PROJECTS.resolve("invalid"));
        equal(List.of(
                "MISSING_VARIABLE products/list.html:4",
                "UNKNOWN_FIELD products/list.html:6",
                "UNKNOWN_FIELD products/add.html:6",
                "MISSING_TEMPLATE ProductController.java:34"), summary(report));
        equal(true, report.hasErrors());
    }

    private static void routes() throws IOException {
        RelationReport report = analyze(Map.of("C.java", """
                @Controller
                @RequestMapping(path = "/shop/")
                public class C {
                    @GetMapping
                    public String a() { return "x"; }
                    @RequestMapping(value = "/b", method = RequestMethod.POST)
                    public String b() { return "x"; }
                    @RequestMapping("c")
                    public String c() { return "/x"; }
                    @DeleteMapping("/d/{id}")
                    public String d() { return "x :: row"; }
                    @GetMapping("/json")
                    @ResponseBody
                    public String e() { return "text"; }
                    public String helper() { return "not a view"; }
                }
                """, "Service.java", """
                @Service
                public class Service {
                    @GetMapping
                    public String a() { return "nothing"; }
                }
                """, "templates/x.html", "<p>x</p>"));
        equal(List.of("GET /shop", "POST /shop/b", "ANY /shop/c", "DELETE /shop/d/{id}"),
                report.routes().stream().map(r -> r.httpMethod() + " " + r.path()).toList());
        equal(List.of(), report.problems());
    }

    private static void implicitAttributes() throws IOException {
        RelationReport report = analyze(Map.of("Product.java", PRODUCT, "C.java", """
                @Controller
                public class C {
                    @ModelAttribute("menu")
                    public String menu() { return "main"; }
                    @PostMapping("/a")
                    public String a(Product item) { return "x"; }
                    @PostMapping("/b")
                    public String b(@ModelAttribute Product item) { return "x"; }
                }
                """, "templates/x.html", "<p th:title=\"${menu}\" th:text=\"${product.name}\">x</p>"));
        equal(List.of(), report.problems());
    }

    private static void otherViews() throws IOException {
        RelationReport report = analyze(Map.of("C.java", """
                @Controller
                public class C {
                    @GetMapping("/a")
                    public String a(int id) { return "redirect:/b/" + id; }
                    @GetMapping("/b")
                    public String b() { return "forward:/a"; }
                    @GetMapping("/c")
                    public String c(String page) { return page; }
                    @GetMapping("/d")
                    public void d() { }
                }
                """));
        equal(List.of("UNRESOLVED_VIEW C.java:8", "UNRESOLVED_VIEW C.java:10"), summary(report));
        equal(false, report.hasErrors());
    }

    private static void nestedTypes() throws IOException {
        RelationReport report = analyze(Map.of(
                "Product.java", PRODUCT,
                "Category.java", CATEGORY,
                "C.java", """
                @Controller
                public class C {
                    private List<Product> all;
                    private Product[] some;
                    @GetMapping("/")
                    public String a(Model model) {
                        model.addAttribute("all", all);
                        model.addAttribute("some", some);
                        model.addAttribute("one", new Product());
                        return "x";
                    }
                }
                """, "templates/x.html", """
                <div>
                  <p th:text="${p.category.title}" th:each="p : ${all}" th:title="${pStat.index}">1</p>
                  <p th:each="p : ${some}" th:text="${p.category.bad1}">2</p>
                  <p th:with="c=${one.category}" th:text="${c.bad2}">3</p>
                  <form th:object="${one}">
                    <i th:text="*{category.title}">4</i>
                    <i th:text="*{category.bad3}">5</i>
                    <b th:object="*{category}"><i th:text="*{title}">6</i></b>
                    <i th:text="${all[0].bad4}">7</i>
                    <i th:text="*{total}">8</i>
                    <i th:text="${one.getCategory().title}">9</i>
                    <i th:text="${one.name.length}">10</i>
                  </form>
                  <a th:href="@{/p/{id}(id=${one.bad5})}">11</a>
                  <i th:text="${one.name == null ? one.bad6 : 'x'}">12</i>
                </div>
                """));
        equal(List.of(
                "class Category has no field 'bad1'",
                "class Category has no field 'bad2'",
                "class Category has no field 'bad3'",
                "class Product has no field 'bad4'",
                "class Product has no field 'bad5'",
                "class Product has no field 'bad6'"),
                report.problems().stream().map(RelationProblem::message).toList());
        equal(List.of(3, 4, 7, 9, 14, 15),
                report.problems().stream().map(RelationProblem::line).toList());
    }

    private static void unknownTypes() throws IOException {
        RelationReport report = analyze(Map.of("Product.java", PRODUCT, "C.java", """
                @Controller
                public class C {
                    private Map<String, Product> map;
                    @GetMapping("/")
                    public String a(Model model) {
                        model.addAttribute("call", service.find());
                        model.addAttribute("map", map);
                        return "x";
                    }
                }
                """, "templates/x.html", """
                <div th:object="${call}">
                  <i th:text="*{anything}">1</i>
                  <i th:each="e : ${map}" th:text="${e.value.anything}">2</i>
                  <i th:if="${#lists.isEmpty(call.items)}" th:text="${param.q}">3</i>
                </div>
                """));
        equal(List.of(), report.problems());
    }

    private static void selectionWithoutObject() throws IOException {
        RelationReport report = analyze(Map.of("C.java", """
                @Controller
                public class C {
                    @GetMapping("/")
                    public String a(Model model) {
                        model.addAttribute("title", "t");
                        return "x";
                    }
                }
                """, "templates/x.html", "<p th:title=\"*{title}\" th:text=\"*{missing}\">x</p>"));
        equal(List.of("MISSING_VARIABLE x.html:1"), summary(report));
    }

    private static void everyRouteChecked() throws IOException {
        RelationReport report = analyze(Map.of("Product.java", PRODUCT, "C.java", """
                @Controller
                public class C {
                    @GetMapping("/a")
                    public String a(Model model) {
                        model.addAttribute("product", new Product());
                        return "x";
                    }
                    @GetMapping("/b")
                    public String b() { return "x"; }
                    @GetMapping("/c")
                    public String c(Model model) {
                        model.addAttribute("product", new Product());
                        return "x";
                    }
                }
                """, "templates/x.html", "<p th:text=\"${product.bad}\">x</p>"));
        // The bad field appears once although two methods lead to it.
        equal(List.of(
                "class Product has no field 'bad'",
                "${product} is not passed by C.b"),
                report.problems().stream().map(RelationProblem::message).toList());
        equal(Kind.MISSING_VARIABLE, report.problems().get(1).kind());
    }

    private static void foreignSymbolTable() {
        ProgramNode program = new ProgramNode("p");
        program.addChild(new TemplateNode("x.html", 1));
        try {
            new RelationAnalyzer().analyze(program, new SymbolTable());
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("A table from another AST was accepted");
    }

    private static void printing() throws IOException {
        RelationReport report = analyzeFolder(PROJECTS.resolve("invalid"));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try (PrintStream capture = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            new RelationReportPrinter().print(report);
        } finally {
            System.setOut(original);
        }
        String text = bytes.toString(StandardCharsets.UTF_8);
        for (String expected : List.of(
                "products/detail (line 34) [MISSING]", "products/list (line 20) [found]",
                "PROBLEMS: 4", "ERROR products/add.html:6 [UNKNOWN_FIELD]")) {
            equal(true, text.contains(expected));
        }
    }

    // ---------- helpers ----------

    /** Writes the files to a temporary project, analyzes it and deletes it again. */
    private static RelationReport analyze(Map<String, String> files) throws IOException {
        Path project = Files.createTempDirectory("relations");
        try {
            for (Map.Entry<String, String> file : files.entrySet()) {
                Path path = project.resolve(file.getKey());
                Files.createDirectories(path.getParent());
                Files.writeString(path, file.getValue());
            }
            return analyzeFolder(project);
        } finally {
            try (var paths = Files.walk(project)) {
                for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
    }

    /** Main is in the default package, so this test cannot import it and parses by itself. */
    private static RelationReport analyzeFolder(Path project) throws IOException {
        List<Path> files;
        try (var paths = Files.walk(project)) {
            files = paths.filter(Files::isRegularFile).sorted().toList();
        }
        ProgramNode program = new ProgramNode("test");
        Map<TemplateNode, String> names = new IdentityHashMap<>();
        for (Path file : files) {
            String name = file.getFileName().toString();
            if (name.endsWith(".java")) {
                JavaSpringParser parser = new JavaSpringParser(
                        new CommonTokenStream(new JavaSpringLexer(CharStreams.fromPath(file))));
                JavaSpringParser.CompilationUnitContext tree = parser.compilationUnit();
                equal(0, parser.getNumberOfSyntaxErrors());
                program.addChild(new JavaSpringAstBuilder(name).build(tree));
            } else if (name.endsWith(".html")) {
                TemplateNode template = TemplateAnalyzer.analyze(file).template().orElseThrow();
                program.addChild(template);
                String path = file.toString().replace('\\', '/');
                names.put(template, path.substring(path.lastIndexOf("/templates/") + 11, path.length() - 5));
            }
        }
        return new RelationAnalyzer().analyze(program, new SymbolTableBuilder(names::get).build(program));
    }

    private static List<String> summary(RelationReport report) {
        return report.problems().stream().map(p -> p.kind() + " " + p.file() + ":" + p.line()).toList();
    }

    private static void equal(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError("expected " + expected + " but got " + actual);
        }
    }
}
