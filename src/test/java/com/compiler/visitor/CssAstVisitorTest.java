package com.compiler.visitor;

import com.compiler.antlr.css.CssLexer;
import com.compiler.antlr.css.CssParser;
import com.compiler.ast.css.CssFunctionNode;
import com.compiler.ast.css.CssSelectorPartNode.Kind;
import com.compiler.ast.css.StylesheetNode;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;

import static com.compiler.visitor.Checks.*;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class CssAstVisitorTest {
    private static final Path CSS = Path.of("src/test/resources/css");

    public static void main(String[] args) throws Exception {
        run("testExternalStylesheet", CssAstVisitorTest::testExternalStylesheet);
        run("testSelectorsAndDeclarations", CssAstVisitorTest::testSelectorsAndDeclarations);
        run("testFunctionsAndSourceOffsets", CssAstVisitorTest::testFunctionsAndSourceOffsets);
        run("testInvalidStylesheetRejected", CssAstVisitorTest::testInvalidStylesheetRejected);
        summary();
    }

    private static final class Errors extends BaseErrorListener {
        int count;

        @Override
        public void syntaxError(Recognizer<?, ?> recognizer, Object symbol, int line,
                                int column, String message, RecognitionException cause) {
            count++;
        }
    }

    record Parsed(CharStream source, CssParser.StylesheetContext tree, int lexerErrors, int parserErrors) {
        StylesheetNode build(String name, int firstLine) {
            equal(0, lexerErrors);
            equal(0, parserErrors);
            return new CssAstVisitor(name, source, firstLine).visitStylesheet(tree);
        }
    }

    static Parsed parse(CharStream source) {
        var lexer = new CssLexer(source);
        var lexErrors = new Errors();
        lexer.removeErrorListeners();
        lexer.addErrorListener(lexErrors);
        var parser = new CssParser(new CommonTokenStream(lexer));
        var syntaxErrors = new Errors();
        parser.removeErrorListeners();
        parser.addErrorListener(syntaxErrors);
        var tree = parser.stylesheet();
        return new Parsed(source, tree, lexErrors.count, syntaxErrors.count);
    }

    private static StylesheetNode external(String name) throws IOException {
        return parse(CharStreams.fromPath(CSS.resolve("valid").resolve(name), UTF_8)).build(name, 1);
    }

    private static void testExternalStylesheet() throws IOException {
        var sheet = external("basic.css");
        equal("basic.css", sheet.getFileName());
        equal(1, sheet.getLineNumber());
        equal(3, sheet.getRules().size());
        var product = sheet.getRules().getFirst();
        equal(".product", product.getSelectors().getFirst().getText());
        equal(List.of("color", "background-color", "font-size"), product.getDeclarations().stream()
                .map(d -> d.getProperty().getName()).toList());
        equal("20px", product.getDeclarations().getLast().getValueText());
        equal(4, product.getDeclarations().getLast().getLineNumber());
        check(Collections.disjoint(verifyTree(sheet), verifyTree(external("basic.css"))),
                "Separate CSS analyses shared a node");
    }

    private static void testSelectorsAndDeclarations() throws IOException {
        var sheet = external("core-features.css");
        var rule = sheet.getRules().get(1);
        var selectors = rule.getSelectors();
        equal(List.of(Kind.DESCENDANT, Kind.CHILD, Kind.ADJACENT_SIBLING, Kind.GENERAL_SIBLING),
                selectors.stream().map(s -> s.getParts().get(1).getKind()).toList());
        equal(Kind.CLASS, selectors.getFirst().getParts().getFirst().getKind());
        equal(Kind.TYPE, selectors.getFirst().getParts().getLast().getKind());
        equal(rule.getDeclarations().getFirst(), rule.getChildren().get(4));
        equal("calc(100% - 20px)", rule.getDeclarations().getLast().getValueText());
        var last = sheet.getRules().getLast();
        var href = last.getSelectors().get(1).getParts().getLast();
        equal(Kind.ATTRIBUTE, href.getKind());
        equal("href", href.getName().getName());
        equal("^=", href.getOperator());
        var background = last.getDeclarations().getLast();
        equal("background-color", background.getProperty().getName());
        check(background.isImportant(), "Missing !important");
    }

    private static void testFunctionsAndSourceOffsets() {
        String css = "\np{\n  width:max(1px,min(2px,3px))\n}";
        var parsed = parse(CharStreams.fromString(css));
        var sheet = parsed.build("products.html", 20);
        equal(20, sheet.getLineNumber());
        var rule = sheet.getRules().getFirst();
        equal(21, rule.getLineNumber());
        var width = rule.getDeclarations().getFirst();
        equal(22, width.getLineNumber());
        var max = child(width.getValues().getFirst(), 0, CssFunctionNode.class);
        equal("max", max.getFunctionName().getName());
        equal("1px", max.getArguments().getFirst().getText());
        var min = child(max.getArguments().get(1), 0, CssFunctionNode.class);
        equal("min", min.getFunctionName().getName());
        equal(22, min.getLineNumber());
        equal("3px", min.getArguments().getLast().getText());

        // Identical characters in a different stream must still be rejected.
        var wrong = new CssAstVisitor("products.html", CharStreams.fromString(css), 20);
        try {
            wrong.visitStylesheet(parsed.tree());
            throw new AssertionError("Visitor accepted a different source stream");
        } catch (IllegalArgumentException expected) {
            check(parsed.source() == parsed.tree().getStart().getInputStream(), "Unexpected parser source");
        }
    }

    private static void testInvalidStylesheetRejected() throws IOException {
        for (String file : List.of("unknown-character.css", "missing-colon.css", "missing-brace.css")) {
            var result = parse(CharStreams.fromPath(CSS.resolve("invalid").resolve(file), UTF_8));
            if (file.equals("unknown-character.css")) {
                check(result.lexerErrors() > 0, "Expected lexer error in " + file);
            } else {
                check(result.parserErrors() > 0, "Expected parser error in " + file);
            }
        }
    }
}
