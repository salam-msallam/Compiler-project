package com.compiler.visitor;

import com.compiler.antlr.template.HtmlCssThymeleafParser;
import com.compiler.antlr.template.HtmlCssThymeleafLexer;
import com.compiler.ast.template.TemplateNode;
import com.compiler.ast.css.StylesheetNode;
import org.antlr.v4.runtime.misc.Interval;
import java.nio.charset.StandardCharsets;
import org.antlr.v4.runtime.tree.*;
import com.compiler.ast.ASTNode;
import org.antlr.v4.runtime.*;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

/** Analyzes one HTML file, its Thymeleaf attributes and its embedded stylesheets. */
public final class TemplateAnalyzer {
    /** A complete template on success, or an immutable list of diagnostics on failure. */
    public record AnalysisResult(Optional<TemplateNode> template, List<AnalysisError> errors) {
        public AnalysisResult {
            errors = List.copyOf(errors);
            if(template.isPresent() != errors.isEmpty()) {
                throw new IllegalArgumentException("Expected either a template or errors");
            }
        }

        public boolean success() {
            return template.isPresent();
        }
    }

    /** Locations refer to the original file, with one-based lines and columns. */
    public record AnalysisError(Path file, int line, int column, String stage, String context, String message) {
        public String format() {
            return file + ":" + line + ":" + column + " [" + stage + "] " + context + ": " + message;
        }
    }

    private final Path file;
    private final CharStream htmlSource;
    private final List<AnalysisError> errors = new ArrayList<>();

    private TemplateAnalyzer(Path file, CharStream htmlSource) {
        this.file = file;
        this.htmlSource = htmlSource;
    }

    public static AnalysisResult analyze(Path file) throws IOException {
        return analyze(file, file.getFileName().toString());
    }

    /** Keep the project-relative path in the AST when different folders share a file name. */
    public static AnalysisResult analyze(Path file, String sourceName) throws IOException {
        return new TemplateAnalyzer(file, CharStreams.fromPath(file, StandardCharsets.UTF_8)).analyze(sourceName);
    }

    private AnalysisResult analyze(String sourceName) {
        HtmlCssThymeleafLexer lexer = new HtmlCssThymeleafLexer(htmlSource);
        collectErrors(lexer, "HTML lexer", "document", 1, 0);
        HtmlCssThymeleafParser parser = new HtmlCssThymeleafParser(new CommonTokenStream(lexer));
        collectErrors(parser, "HTML parser", "document", 1, 0);
        HtmlCssThymeleafParser.DocumentContext document = parser.document();
        if(errors.isEmpty() && (document.EOF() == null || hasRecovery(document))) {
            throw new IllegalStateException("Incomplete or recovered HTML without diagnostics");
        }
        if(!errors.isEmpty()) {
            return new AnalysisResult(Optional.empty(), errors);
        }

        HtmlAstVisitor visitor = new HtmlAstVisitor(sourceName, this);
        TemplateNode template = visitor.visitDocument(document);
        return new AnalysisResult(errors.isEmpty() ? Optional.of(template) : Optional.empty(), errors);
    }

    private boolean hasRecovery(ParseTree tree) {
        if(tree instanceof ErrorNode || (tree instanceof ParserRuleContext context && context.exception != null)) {
            return true;
        }
        for(int i = 0; i < tree.getChildCount(); i++) {
            if(hasRecovery(tree.getChild(i))) {
                return true;
            }
        }
        return false;
    }

    void reportTagMismatch(String opening, Token closing) {
        errors.add(new AnalysisError(file, closing.getLine(), closing.getCharPositionInLine() + 1,
            "HTML validation", "<" + opening + ">", "Expected </" + opening + "> but found </" + closing.getText() + ">"));
    }

    List<ASTNode> analyzeThymeleafAttribute(HtmlCssThymeleafParser.AttributeContext ctx) {
        String name = ctx.NAME().getText();
        if(ctx.attributeValue() == null) {
            Token token = ctx.NAME().getSymbol();
            errors.add(new AnalysisError(file, token.getLine(), token.getCharPositionInLine() + 1, "Thymeleaf attribute", name, "Missing attribute value"));
            return List.of();
        }

        Token value = ctx.attributeValue().getStart();
        String raw = value.getText();
        // Both quoted token types guarantee matching delimiters in HtmlLexer.
        int offset = value.getType() == HtmlCssThymeleafLexer.UNQUOTED_VALUE ? 0 : 1;
        CharStream source = CharStreams.fromString(raw.substring(offset, raw.length() - offset));
        int line = value.getLine();
        int column = value.getCharPositionInLine() + offset;
        int previousErrors = errors.size();
        HtmlCssThymeleafLexer lexer = new HtmlCssThymeleafLexer(source);
        lexer.mode(HtmlCssThymeleafLexer.TH_MODE);
        collectErrors(lexer, "Thymeleaf lexer", name, line, column);
        HtmlCssThymeleafParser parser = new HtmlCssThymeleafParser(new CommonTokenStream(lexer));
        collectErrors(parser, "Thymeleaf parser", name, line, column);
        ParserRuleContext entry = switch(name.toLowerCase(Locale.ROOT)) {
            case "th:each" -> parser.eachAttr();
            case "th:with", "th:attr" -> parser.withAttr();
            case "th:replace", "th:insert", "th:include" -> parser.fragmentAttr();
            default -> parser.exprAttr();
        };
        if(errors.size() != previousErrors) {
            return List.of();
        }
        return new ThymeleafAstVisitor(source, line).buildAttributeNodes(entry);
    }

    /** Parse the original characters between the two tags, including any leading newlines. */
    Optional<StylesheetNode> analyzeStyleElement(HtmlCssThymeleafParser.NormalElementContext ctx) {
        Token opening = ctx.openTag().TAG_OPEN().getSymbol();
        Token endOfOpen = ctx.openTag().TAG_CLOSE().getSymbol();
        Token startOfClose = ctx.closeTag().TAG_OPEN().getSymbol();
        int start = endOfOpen.getStopIndex() + 1;
        int end = startOfClose.getStartIndex() - 1;
        String css = start > end ? "" : htmlSource.getText(Interval.of(start, end));
        CharStream source = CharStreams.fromString(css);
        int line = endOfOpen.getLine();
        int column = endOfOpen.getCharPositionInLine() + 1;
        String context = "<style> at " + opening.getLine() + ":" + (opening.getCharPositionInLine() + 1);

        int previousErrors = errors.size();
        HtmlCssThymeleafLexer lexer = new HtmlCssThymeleafLexer(source);
        lexer.mode(HtmlCssThymeleafLexer.CSS_MODE);
        collectErrors(lexer, "CSS lexer", context, line, column);
        HtmlCssThymeleafParser parser = new HtmlCssThymeleafParser(new CommonTokenStream(lexer));
        collectErrors(parser, "CSS parser", context, line, column);
        HtmlCssThymeleafParser.StylesheetContext sheet = parser.stylesheet();
        if(errors.size() != previousErrors) {
            return Optional.empty();
        }
        if(sheet.EOF() == null || hasRecovery(sheet)) {
            throw new IllegalStateException("Incomplete or recovered CSS without diagnostics");
        }
        CssAstVisitor visitor = new CssAstVisitor(file.getFileName().toString(), source, line);
        return Optional.of(visitor.visitStylesheet(sheet));
    }

    /** Only the first local line begins partway through an HTML source line. */
    private void collectErrors(Recognizer<?, ?> recognizer, String stage, String context, int startLine, int startColumn) {
        recognizer.removeErrorListeners();
        recognizer.addErrorListener(new BaseErrorListener() {
            @Override
            public void syntaxError(Recognizer<?, ?> source, Object offendingSymbol, int line, int charPositionInLine, String message, RecognitionException cause) {
                int column = charPositionInLine + 1 + (line == 1 ? startColumn : 0);
                errors.add(new AnalysisError(file, startLine + line - 1, column, stage, context, ReadableTokens.in(message)));
            }
        });
    }
}
