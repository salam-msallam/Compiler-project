package com.compiler.visitor;

import com.compiler.antlr.html.HtmlParser;
import com.compiler.antlr.html.HtmlParserBaseVisitor;
import com.compiler.ast.ASTNode;
import com.compiler.ast.template.AttributeNode;
import com.compiler.ast.template.DoctypeNode;
import com.compiler.ast.template.ElementNode;
import com.compiler.ast.template.ElementType;
import com.compiler.ast.template.TemplateNode;
import com.compiler.ast.template.TextNode;
import java.util.List;
import org.antlr.v4.runtime.Token;

/** Builds a template AST from a successfully parsed HTML document. */
public final class HtmlAstVisitor extends HtmlParserBaseVisitor<ASTNode> {

    private final String fileName;
    private final TemplateAnalyzer analyzer;

    /** Standalone HTML mode leaves all attribute values uninterpreted. */
    public HtmlAstVisitor(String fileName) {
        this(fileName, null);
    }

    HtmlAstVisitor(String fileName, TemplateAnalyzer analyzer) {
        this.fileName = fileName;
        this.analyzer = analyzer;
    }

    @Override
    public TemplateNode visitDocument(HtmlParser.DocumentContext ctx) {
        TemplateNode template = new TemplateNode(fileName, ctx.getStart().getLine());
        if (ctx.DOCTYPE() != null) {
            Token doctype = ctx.DOCTYPE().getSymbol();
            template.addChild(new DoctypeNode(doctype.getText(), doctype.getLine()));
        }
        addContent(template, ctx.content());
        return template;
    }

    /** Skip comments and formatting-only text, preserving other text verbatim. */
    @Override
    public ASTNode visitContent(HtmlParser.ContentContext ctx) {
        if (ctx.element() != null) {
            return visit(ctx.element());
        }
        if (ctx.TEXT() != null) {
            Token text = ctx.TEXT().getSymbol();
            if (!text.getText().isBlank()) {
                return new TextNode(text.getText(), text.getLine());
            }
        }
        return null;
    }

    @Override
    public ElementNode visitNormalElement(HtmlParser.NormalElementContext ctx) {
        HtmlParser.OpenTagContext openTag = ctx.openTag();
        ElementNode element = new ElementNode(
                openTag.tagName().getText(), ElementType.NORMAL, openTag.getStart().getLine());
        addAttributes(element, openTag.attribute());
        if (analyzer != null && element.getTagName().equalsIgnoreCase("style")) {
            analyzer.analyzeStyleElement(ctx).ifPresent(element::addChild);
        } else {
            addContent(element, ctx.content());
        }
        if (analyzer != null) {
            Token closing = ctx.closeTag().tagName().getStart();
            if (!element.getTagName().equalsIgnoreCase(closing.getText())) {
                analyzer.reportTagMismatch(element.getTagName(), closing);
            }
        }
        return element;
    }

    @Override
    public ElementNode visitSelfClosingElement(HtmlParser.SelfClosingElementContext ctx) {
        ElementNode element = new ElementNode(
                ctx.tagName().getText(), ElementType.SELF_CLOSING, ctx.getStart().getLine());
        addAttributes(element, ctx.attribute());
        return element;
    }

    @Override
    public ElementNode visitVoidElement(HtmlParser.VoidElementContext ctx) {
        ElementNode element = new ElementNode(
                ctx.VOID_TAG_NAME().getText(), ElementType.VOID, ctx.getStart().getLine());
        addAttributes(element, ctx.attribute());
        return element;
    }

    @Override
    public AttributeNode visitAttribute(HtmlParser.AttributeContext ctx) {
        String value = ctx.attributeValue() == null ? null : ctx.attributeValue().getText();
        String name = ctx.NAME().getText();
        AttributeNode attribute = new AttributeNode(name, value, ctx.getStart().getLine());
        if (analyzer != null && name.regionMatches(true, 0, "th:", 0, 3)) {
            analyzer.analyzeThymeleafAttribute(ctx).forEach(attribute::addChild);
        }
        return attribute;
    }

    private void addAttributes(ElementNode element, List<HtmlParser.AttributeContext> attributes) {
        for (HtmlParser.AttributeContext attribute : attributes) {
            element.addChild(visitAttribute(attribute));
        }
    }

    private void addContent(ASTNode parent, List<HtmlParser.ContentContext> content) {
        for (HtmlParser.ContentContext item : content) {
            ASTNode child = visitContent(item);
            if (child != null) {
                parent.addChild(child);
            }
        }
    }
}
