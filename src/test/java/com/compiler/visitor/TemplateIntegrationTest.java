package com.compiler.visitor;

import com.compiler.antlr.html.HtmlLexer;
import com.compiler.antlr.html.HtmlParser;
import com.compiler.ast.ASTNode;
import com.compiler.ast.IdentifierNode;
import com.compiler.ast.css.StylesheetNode;
import com.compiler.ast.template.*;
import com.compiler.printer.ASTPrinter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;

import static com.compiler.visitor.Checks.*;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class TemplateIntegrationTest {
    private static final Path VALID = FIXTURES.resolve("valid");

    public static void main(String[] args) throws Exception {
        run("testCompleteProductTemplate", TemplateIntegrationTest::testCompleteProductTemplate);
        run("testHtmlChildOrdering", TemplateIntegrationTest::testHtmlChildOrdering);
        run("testThymeleafEntryRules", TemplateIntegrationTest::testThymeleafEntryRules);
        run("testEmbeddedStylesheets", TemplateIntegrationTest::testEmbeddedStylesheets);
        run("testRawStyleContent", TemplateIntegrationTest::testRawStyleContent);
        run("testMultilineSourceLocations", TemplateIntegrationTest::testMultilineSourceLocations);
        run("testStandaloneHtmlVisitor", TemplateIntegrationTest::testStandaloneHtmlVisitor);
        run("testCompleteAstPrinting", TemplateIntegrationTest::testCompleteAstPrinting);
        summary();
    }

    private static TemplateNode analyze(Path file) throws IOException {
        var result = TemplateAnalyzer.analyze(file);
        check(result.success() && result.errors().isEmpty(), "Analysis failed " + result.errors());
        return result.template().orElseThrow();
    }

    private static TemplateNode products() throws IOException {
        return analyze(VALID.resolve("products.html"));
    }

    private static ElementNode element(ASTNode parent, int index, String tag) {
        var element = child(parent, index, ElementNode.class);
        equal(tag, element.getTagName());
        return element;
    }

    private static AttributeNode attribute(ASTNode parent, int index, String name, String raw) {
        var attr = child(parent, index, AttributeNode.class);
        equal(name, attr.getName());
        equal(raw, attr.getValue());
        return attr;
    }

    private static void testCompleteProductTemplate() throws IOException {
        var root = products();
        equal("products.html", root.getFileName());
        equal(1, root.getLineNumber());
        var nodes = verifyTree(root);
        equal(100, nodes.size());
        equal(1L, nodes.stream().filter(TemplateNode.class::isInstance).count());
        equal(2L, nodes.stream().filter(StylesheetNode.class::isInstance).count());
        var head = element(element(root, 1, "html"), 2, "head");
        var first = child(element(head, 3, "style"), 0, StylesheetNode.class);
        equal(7, first.getLineNumber());
        var rule = first.getRules().getFirst();
        equal(8, rule.getLineNumber());
        equal(2, rule.getSelectors().size());
        equal("#items > .card", rule.getSelectors().getFirst().getText());
        equal(List.of("padding", "color"), rule.getDeclarations().stream()
                .map(d -> d.getProperty().getName()).toList());
        equal(10, rule.getDeclarations().getLast().getLineNumber());
    }

    private static void testHtmlChildOrdering() throws IOException {
        var root = products();
        equal(2, root.getChildren().size());
        equal("<!DOCTYPE html>", child(root, 0, DoctypeNode.class).getDeclaration());
        var html = element(root, 1, "html");
        attribute(html, 0, "lang", "\"ar\"");
        attribute(html, 1, "dir", "\"rtl\"");
        var head = element(html, 2, "head");
        equal(ElementType.NORMAL, element(html, 3, "body").getElementType());
        equal(ElementType.SELF_CLOSING, element(head, 0, "meta").getElementType());
        equal("المنتجات", child(element(head, 1, "title"), 0, TextNode.class).getText());
        var link = element(head, 2, "link");
        equal(ElementType.VOID, link.getElementType());
        equal(2, link.getChildren().size());
        attribute(link, 0, "rel", "\"stylesheet\"");
        attribute(link, 1, "href", "\"/css/shop.css\"");
        var print = element(head, 4, "style");
        attribute(print, 0, "media", "\"print\"");
        equal(13, child(print, 1, StylesheetNode.class).getLineNumber());
    }

    private static void testThymeleafEntryRules() throws IOException {
        var body = element(element(products(), 1, "html"), 3, "body");
        var replace = attribute(element(body, 0, "header"), 0, "th:replace", "\"~{layout :: header}\"");
        var fragment = child(replace, 0, FragmentExprNode.class);
        equal("layout", fragment.getTemplateName());
        equal("header", fragment.getFragmentName());

        var ul = element(body, 1, "ul");
        var condition = attribute(ul, 1, "th:if", "\"${!products.isEmpty()}\"");
        var unary = child(child(condition, 0, VariableExprNode.class), 0, UnaryExprNode.class);
        equal("!", unary.getOperator());
        var call = child(unary, 0, MethodCallNode.class);
        equal("isEmpty", call.getMethodName().getName());
        equal("products", child(call, 0, IdentifierNode.class).getName());

        var li = element(ul, 2, "li");
        var each = child(attribute(li, 1, "th:each", "\"p : ${products}\""), 0, EachNode.class);
        equal("p", each.getIterationVariable().getName());
        equal(null, each.getStatusVariable());
        equal("products", child(each.getCollection(), 0, IdentifierNode.class).getName());
        var with = attribute(li, 2, "th:with", "\"label=${p.available ? p.name : 'نفد'}\"");
        var assignment = child(with, 0, AssignmentNode.class);
        equal("label", assignment.getName().getName());
        var ternary = child(assignment.getValue(), 0, ConditionalExprNode.class);
        equal("? :", ternary.getOperator());
        equal("available", child(ternary, 0, MemberAccessNode.class).getProperty().getName());
        equal("name", child(ternary, 1, MemberAccessNode.class).getProperty().getName());

        var anchor = element(li, 3, "a");
        var href = attribute(anchor, 0, "th:href", "\"@{/product(id=${p.id})}\"");
        var link = child(href, 0, LinkExprNode.class);
        equal("/product", link.getPath());
        equal("id", link.getParameters().getFirst().getName().getName());
        attribute(anchor, 1, "th:text", "\"${label}\"");
    }

    private static void testEmbeddedStylesheets() throws IOException {
        var root = analyze(VALID.resolve("styles.html"));
        verifyTree(root);
        equal(6, root.getChildren().size());
        for (int i = 0; i < 4; i++) {
            var style = element(root, i, i == 0 ? "StYle" : "style");
            int attributes = i == 0 ? 2 : 0;
            equal(attributes + 1, style.getChildren().size());
            var sheet = child(style, attributes, StylesheetNode.class);
            equal("styles.html", sheet.getFileName());
            equal(i == 0 ? 1 : 0, sheet.getRules().size());
            equal(i == 0 ? 1 : i + 3, sheet.getLineNumber());
        }
        var empty = element(root, 4, "style");
        equal(ElementType.SELF_CLOSING, empty.getElementType());
        equal(1, empty.getChildren().size());
        attribute(empty, 0, "id", "\"empty\"");
        var inline = attribute(element(root, 5, "p"), 0, "style", "\"color:red\"");
        equal(0, inline.getChildren().size());
    }

    private static void testRawStyleContent() throws IOException {
        var style = element(analyze(VALID.resolve("styles.html")), 0, "StYle");
        attribute(style, 0, "media", "\"screen\"");
        var condition = attribute(style, 1, "th:if", "\"${ok}\"");
        child(condition, 0, VariableExprNode.class);
        var sheet = child(style, 2, StylesheetNode.class);
        var rule = sheet.getRules().getFirst();
        equal(2, rule.getLineNumber());
        equal("'<b>ع😀</b>'", rule.getDeclarations().getFirst().getValueText());
    }

    private static void testMultilineSourceLocations() throws IOException {
        String input = Files.readString(VALID.resolve("multiline.html")).replace("\r\n", "\n");
        Path file = Files.createTempFile("member3-lines-", ".html");
        try {
            for (String newline : List.of("\n", "\r\n")) {
                Files.writeString(file, input.replace("\n", newline));
                var root = analyze(file);
                var sheet = child(element(root, 0, "style"), 1, StylesheetNode.class);
                equal(2, sheet.getLineNumber());
                var width = sheet.getRules().getFirst().getDeclarations().getFirst();
                equal(3, width.getLineNumber());
                equal("var(" + newline + "    --gap, 2px)", width.getValueText());
                var text = attribute(element(root, 1, "p"), 0, "th:text",
                        "\"  |أهلاً 😀" + newline + " ${user} !|  \"");
                equal(6, text.getLineNumber());
                var subst = child(text, 0, LiteralSubstNode.class);
                equal(7, subst.getLineNumber());
                equal(8, child(subst, 1, VariableExprNode.class).getLineNumber());
            }
        } finally {
            Files.deleteIfExists(file);
        }
    }

    private static void testStandaloneHtmlVisitor() throws IOException {
        var lexer = new HtmlLexer(CharStreams.fromPath(VALID.resolve("styles.html"), UTF_8));
        var parser = new HtmlParser(new CommonTokenStream(lexer));
        var document = parser.document();
        equal(0, parser.getNumberOfSyntaxErrors());
        var root = new HtmlAstVisitor("styles.html").visitDocument(document);
        var style = element(root, 0, "StYle");
        equal(3, style.getChildren().size());
        equal(0, child(style, 1, AttributeNode.class).getChildren().size());
        var raw = child(style, 2, TextNode.class);
        equal("\n  /* a < b */ p{content:'<b>ع😀</b>'}\n", raw.getText().replace("\r\n", "\n"));
    }

    private static void testCompleteAstPrinting() throws IOException {
        var root = products();
        var bytes = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try (var capture = new PrintStream(bytes, true, UTF_8)) {
            System.setOut(capture);
            new ASTPrinter().print(root);
        } finally {
            System.setOut(original);
        }
        String expected = Files.readString(FIXTURES.resolve("expected/products.ast.txt"));
        equal(expected.replace("\r\n", "\n"), bytes.toString(UTF_8).replace("\r\n", "\n"));
    }
}

/** Shared by the three command-line tests. Each main runs in its own JVM. */
final class Checks {
    static final Path FIXTURES = Path.of("src/test/resources/member3");
    private static int methods;
    private static int checks;

    interface Test {
        void execute() throws Exception;
    }

    static void run(String name, Test test) throws Exception {
        int before = checks;
        try {
            test.execute();
            checkCountIncreased(before);
        } catch (Exception | AssertionError failure) {
            System.err.println("FAIL " + name);
            throw failure;
        }
        methods++;
        System.out.println("PASS " + name + " (" + (checks - before) + " checks)");
    }

    private static void checkCountIncreased(int before) {
        if (checks == before) throw new AssertionError("No checks executed");
    }

    static void summary() {
        System.out.println("PASS methods=" + methods + " checks=" + checks);
    }

    static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    static void equal(Object expected, Object actual) {
        check(Objects.equals(expected, actual), "Expected " + expected + ", got " + actual);
    }

    static <T extends ASTNode> T child(ASTNode parent, int index, Class<T> type) {
        var node = parent.getChildren().get(index);
        check(type.isInstance(node), "Expected " + type.getSimpleName() + " at child " + index
                + " of " + parent.getNodeName() + " on line " + parent.getLineNumber());
        return type.cast(node);
    }

    static void immutable(List<?> list) {
        try {
            list.clear();
            throw new AssertionError("List allowed clear()");
        } catch (UnsupportedOperationException expected) {
            checks++;
        }
    }

    static Set<ASTNode> verifyTree(ASTNode root) {
        Set<ASTNode> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        visit(root, seen);
        return seen;
    }

    private static void visit(ASTNode node, Set<ASTNode> seen) {
        check(node != null, "Null AST child");
        check(seen.add(node), "Cycle or shared node at " + node.getNodeName());
        equal(node.getClass().getSimpleName(), node.getNodeName());
        check(node.getLineNumber() > 0, "Missing source line on " + node.getNodeName());
        immutable(node.getChildren());
        for (ASTNode child : node.getChildren()) visit(child, seen);
    }
}
