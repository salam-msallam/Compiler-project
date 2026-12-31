package com.compiler.visitor;

import com.compiler.visitor.TemplateAnalyzer.AnalysisError;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.antlr.v4.runtime.CharStreams;

import static com.compiler.visitor.Checks.*;

public final class TemplateErrorTest {
    private static final Path INVALID = FIXTURES.resolve("invalid");

    public static void main(String[] args) throws Exception {
        run("testInvalidHtmlStopsAnalysis", TemplateErrorTest::testInvalidHtmlStopsAnalysis);
        run("testMismatchedTags", TemplateErrorTest::testMismatchedTags);
        run("testMissingStyleClosingTag", TemplateErrorTest::testMissingStyleClosingTag);
        run("testInvalidThymeleafExpression", TemplateErrorTest::testInvalidThymeleafExpression);
        run("testCssLexerOnlyError", TemplateErrorTest::testCssLexerOnlyError);
        run("testMultipleEmbeddedErrors", TemplateErrorTest::testMultipleEmbeddedErrors);
        summary();
    }

    private static List<AnalysisError> rejected(Path file) throws IOException {
        var result = TemplateAnalyzer.analyze(file);
        check(!result.success(), "Unexpected success for " + file);
        check(result.template().isEmpty(), "Partial template returned");
        var errors = result.errors();
        check(!errors.isEmpty(), "No diagnostics for " + file);
        immutable(errors);
        for (var error : errors) {
            equal(file, error.file());
            check(!error.message().isBlank(), "Empty diagnostic");
        }
        return errors;
    }

    private static List<AnalysisError> rejectedSource(String html) throws IOException {
        Path file = Files.createTempFile("member3-invalid-", ".html");
        try {
            return rejected(Files.writeString(file, html));
        } finally {
            Files.deleteIfExists(file);
        }
    }

    private static void location(AnalysisError error, String stage, String context, int line, int column) {
        equal(stage, error.stage());
        equal(context, error.context());
        equal(line, error.line());
        equal(column, error.column());
    }

    private static void testInvalidHtmlStopsAnalysis() throws IOException {
        // Both embedded languages also have errors, but the HTML token stream is invalid.
        var errors = rejected(INVALID.resolve("invalid-html.html"));
        equal(1, errors.size());
        location(errors.getFirst(), "HTML lexer", "document", 1, 7);
        var incomplete = rejectedSource("<main th:text>");
        equal(1, incomplete.size());
        location(incomplete.getFirst(), "HTML parser", "document", 1, 15);
    }

    private static void testMismatchedTags() throws IOException {
        var errors = rejectedSource("<section>\n  </article>");
        equal(1, errors.size());
        location(errors.getFirst(), "HTML validation", "<section>", 2, 5);
    }

    private static void testMissingStyleClosingTag() throws IOException {
        var errors = rejectedSource("<style>\np{}");
        equal(1, errors.size());
        location(errors.getFirst(), "HTML parser", "document", 2, 4);
    }

    private static void testInvalidThymeleafExpression() throws IOException {
        for (String newline : List.of("\n", "\r\n")) {
            var errors = rejectedSource("<p th:text=" + newline + "  '  1 2'></p>");
            equal(1, errors.size());
            location(errors.getFirst(), "Thymeleaf parser", "th:text", 2, 8);
        }
    }

    private static void testCssLexerOnlyError() throws IOException {
        Path file = INVALID.resolve("invalid-style.html");
        String html = Files.readString(file);
        String css = html.substring(html.indexOf('>') + 1, html.indexOf("</style>"));
        var parsed = CssAstVisitorTest.parse(CharStreams.fromString(css));
        equal(1, parsed.lexerErrors());
        equal(0, parsed.parserErrors());
        var errors = rejected(file);
        equal(1, errors.size());
        location(errors.getFirst(), "CSS lexer", "<style> at 1:1", 1, 12);
    }

    private static void testMultipleEmbeddedErrors() throws IOException {
        var errors = rejected(INVALID.resolve("mixed-errors.html"));
        equal(4, errors.size());
        location(errors.get(0), "CSS parser", "<style> at 2:3", 2, 18);
        location(errors.get(1), "CSS lexer", "<style> at 4:3", 4, 14);
        location(errors.get(2), "Thymeleaf parser", "th:text", 5, 19);
        location(errors.get(3), "Thymeleaf attribute", "th:if", 5, 22);

        for (String newline : List.of("\n", "\r\n")) {
            var multiline = rejectedSource("<style id='😀'>p{x:@red}</style>" + newline
                    + "<style>" + newline + "  p{x:}</style>");
            equal(2, multiline.size());
            location(multiline.get(0), "CSS lexer", "<style> at 1:1", 1, 19);
            location(multiline.get(1), "CSS parser", "<style> at 2:1", 3, 7);
        }
    }
}
