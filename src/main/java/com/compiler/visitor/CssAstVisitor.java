package com.compiler.visitor;

import com.compiler.antlr.css.CssParser;
import com.compiler.antlr.css.CssParserBaseVisitor;
import com.compiler.ast.ASTNode;
import com.compiler.ast.IdentifierNode;
import com.compiler.ast.LiteralNode;
import com.compiler.ast.css.CssDeclarationNode;
import com.compiler.ast.css.CssFunctionNode;
import com.compiler.ast.css.CssRuleNode;
import com.compiler.ast.css.CssSelectorNode;
import com.compiler.ast.css.CssSelectorPartNode;
import com.compiler.ast.css.CssSelectorPartNode.Kind;
import com.compiler.ast.css.CssValueNode;
import com.compiler.ast.css.StylesheetNode;
import java.util.Iterator;
import java.util.Objects;
import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.misc.Interval;
import org.antlr.v4.runtime.tree.ErrorNode;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.RuleNode;

/**
 * Builds a CSS stylesheet AST. The caller must check both lexer and
 * parser errors before visiting, since skipped input may leave no error node.
 */
public final class CssAstVisitor extends CssParserBaseVisitor<ASTNode> {

    private final String fileName;
    private final CharStream source;
    private final int sourceStartLine;

    /** External CSS starts at line one. */
    public CssAstVisitor(String fileName, CharStream source) {
        this(fileName, source, 1);
    }

    /**
     * @param fileName original source file name
     * @param source the same character stream used by the CSS lexer
     * @param sourceStartLine original line of the first character in the stream
     */
    public CssAstVisitor(String fileName, CharStream source, int sourceStartLine) {
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("fileName must not be blank");
        }
        this.fileName = fileName;
        this.source = Objects.requireNonNull(source, "source must not be null");
        if (sourceStartLine < 1) {
            throw new IllegalArgumentException("sourceStartLine must be at least one");
        }
        this.sourceStartLine = sourceStartLine;
    }

    /** Avoid silently returning the last child of an unsupported rule. */
    @Override
    public ASTNode visitChildren(RuleNode node) {
        throw new UnsupportedOperationException(
                "Unsupported CSS rule: " + node.getClass().getSimpleName());
    }

    /** Visit a complete stylesheet from the original stream, even if it contains only EOF. */
    @Override
    public StylesheetNode visitStylesheet(CssParser.StylesheetContext ctx) {
        Objects.requireNonNull(ctx, "stylesheet must not be null");
        if (ctx.getStart() == null || ctx.getStart().getInputStream() != source
                || ctx.EOF() == null || ctx.EOF().getSymbol().getInputStream() != source) {
            throw new IllegalArgumentException("Expected a complete stylesheet from " + fileName);
        }
        rejectRecoveredSyntax(ctx);
        StylesheetNode sheet = new StylesheetNode(fileName, originalLine(ctx.getStart()));
        for (CssParser.CssRuleContext rule : ctx.cssRule()) {
            sheet.addChild(requiredVisit(rule));
        }
        return sheet;
    }

    @Override
    public CssRuleNode visitCssRule(CssParser.CssRuleContext ctx) {
        CssRuleNode rule = new CssRuleNode(originalLine(ctx.getStart()));
        addSelectors(rule, ctx.selectorList());
        if (ctx.declarationList() != null) {
            for (CssParser.DeclarationContext declaration : ctx.declarationList().declaration()) {
                rule.addChild(requiredVisit(declaration));
            }
        }
        return rule;
    }

    private void addSelectors(ASTNode parent, CssParser.SelectorListContext ctx) {
        for (CssParser.ComplexSelectorContext selector : ctx.complexSelector()) {
            parent.addChild(requiredVisit(selector));
        }
    }

    @Override
    public CssSelectorNode visitComplexSelector(CssParser.ComplexSelectorContext ctx) {
        CssSelectorNode selector = new CssSelectorNode(sourceText(ctx), originalLine(ctx.getStart()));
        Iterator<CssParser.CompoundSelectorContext> compounds = ctx.compoundSelector().iterator();
        addCompoundParts(selector, compounds.next());
        for (CssParser.CombinatorContext combinator : ctx.combinator()) {
            selector.addChild(requiredVisit(combinator));
            addCompoundParts(selector, compounds.next());
        }
        return selector;
    }

    private void addCompoundParts(CssSelectorNode selector, CssParser.CompoundSelectorContext ctx) {
        if (ctx.typeSelector() != null) {
            selector.addChild(requiredVisit(ctx.typeSelector()));
        }
        for (CssParser.SimpleSelectorContext simple : ctx.simpleSelector()) {
            selector.addChild(requiredVisit(simple));
        }
    }

    @Override
    public CssSelectorPartNode visitCombinator(CssParser.CombinatorContext ctx) {
        if (ctx.requiredSpacing() != null) {
            // This grammar also treats a comment alone as descendant spacing.
            return selectorPart(Kind.DESCENDANT, ctx.requiredSpacing());
        }
        CssParser.ExplicitCombinatorContext operator = ctx.explicitCombinator();
        Kind kind = switch (operator.getStart().getType()) {
            case CssParser.GREATER -> Kind.CHILD;
            case CssParser.PLUS -> Kind.ADJACENT_SIBLING;
            case CssParser.TILDE -> Kind.GENERAL_SIBLING;
            default -> throw new UnsupportedOperationException("Unsupported CSS combinator");
        };
        // Surrounding comments and spacing remain in the full selector text.
        return selectorPart(kind, operator);
    }

    private CssSelectorPartNode selectorPart(Kind kind, ParserRuleContext ctx) {
        return new CssSelectorPartNode(kind, sourceText(ctx), originalLine(ctx.getStart()));
    }

    @Override
    public CssSelectorPartNode visitTypeSelector(CssParser.TypeSelectorContext ctx) {
        if (ctx.STAR() != null) {
            return selectorPart(Kind.UNIVERSAL, ctx);
        }
        CssSelectorPartNode part = selectorPart(Kind.TYPE, ctx);
        part.addChild(requiredVisit(ctx.identifier()));
        return part;
    }

    @Override
    public CssSelectorPartNode visitSimpleSelector(CssParser.SimpleSelectorContext ctx) {
        if (ctx.classSelector() != null) {
            return visitClassSelector(ctx.classSelector());
        }
        if (ctx.idSelector() != null) {
            return visitIdSelector(ctx.idSelector());
        }
        if (ctx.attributeSelector() != null) {
            return visitAttributeSelector(ctx.attributeSelector());
        }
        if (ctx.pseudoSelector() != null) {
            return visitPseudoSelector(ctx.pseudoSelector());
        }
        throw new UnsupportedOperationException("Unsupported simple CSS selector");
    }

    @Override
    public CssSelectorPartNode visitClassSelector(CssParser.ClassSelectorContext ctx) {
        CssSelectorPartNode part = selectorPart(Kind.CLASS, ctx);
        part.addChild(requiredVisit(ctx.identifier()));
        return part;
    }

    @Override
    public CssSelectorPartNode visitIdSelector(CssParser.IdSelectorContext ctx) {
        CssSelectorPartNode part = selectorPart(Kind.ID, ctx);
        Token hash = ctx.HASH_VALUE().getSymbol();
        String name = sourceSlice(hash.getStartIndex() + 1, hash.getStopIndex() + 1);
        part.addChild(new IdentifierNode(name, originalLine(hash)));
        return part;
    }

    @Override
    public CssSelectorPartNode visitAttributeSelector(CssParser.AttributeSelectorContext ctx) {
        String operator = ctx.attributeOperator() == null ? null : sourceText(ctx.attributeOperator());
        CssSelectorPartNode part = new CssSelectorPartNode(
                Kind.ATTRIBUTE, sourceText(ctx), operator, originalLine(ctx.getStart()));
        part.addChild(requiredVisit(ctx.identifier()));
        if (ctx.attributeValue() != null) {
            part.addChild(requiredVisit(ctx.attributeValue()));
        }
        return part;
    }

    @Override
    public ASTNode visitAttributeValue(CssParser.AttributeValueContext ctx) {
        return ctx.identifier() == null ? literal(ctx) : requiredVisit(ctx.identifier());
    }

    @Override
    public CssSelectorPartNode visitPseudoSelector(CssParser.PseudoSelectorContext ctx) {
        Kind kind = ctx.COLON().size() == 2 ? Kind.PSEUDO_ELEMENT : Kind.PSEUDO_CLASS;
        CssSelectorPartNode part = selectorPart(kind, ctx);
        part.addChild(requiredVisit(ctx.identifier()));
        if (ctx.pseudoArgument() != null) {
            addPseudoArguments(part, ctx.pseudoArgument());
        }
        return part;
    }

    private void addPseudoArguments(CssSelectorPartNode part, CssParser.PseudoArgumentContext ctx) {
        if (ctx.selectorList() != null) {
            addSelectors(part, ctx.selectorList());
        } else {
            addValueGroups(part, ctx.value());
        }
    }

    @Override
    public CssDeclarationNode visitDeclaration(CssParser.DeclarationContext ctx) {
        rejectRecoveredSyntax(ctx);
        CssDeclarationNode declaration = new CssDeclarationNode(
                sourceText(ctx.value()), ctx.important() != null, originalLine(ctx.getStart()));
        declaration.addChild(requiredVisit(ctx.identifier()));
        addValueGroups(declaration, ctx.value());
        return declaration;
    }

    /** Each comma-separated group contributes exactly one value node. */
    private void addValueGroups(ASTNode parent, CssParser.ValueContext ctx) {
        for (CssParser.ValueSequenceContext sequence : ctx.valueSequence()) {
            parent.addChild(requiredVisit(sequence));
        }
    }

    @Override
    public CssValueNode visitValueSequence(CssParser.ValueSequenceContext ctx) {
        CssValueNode value = new CssValueNode(sourceText(ctx), originalLine(ctx.getStart()));
        for (CssParser.ValueAtomContext atom : ctx.valueAtom()) {
            value.addChild(requiredVisit(atom));
        }
        return value;
    }

    @Override
    public ASTNode visitValueAtom(CssParser.ValueAtomContext ctx) {
        if (ctx.functionCall() != null) {
            return requiredVisit(ctx.functionCall());
        }
        // A unit is also an identifier. Keep the sign, number and unit together.
        if (ctx.NUMBER() != null || ctx.HASH_VALUE() != null || ctx.STRING() != null) {
            return literal(ctx);
        }
        if (ctx.identifier() != null) {
            return requiredVisit(ctx.identifier());
        }
        if (ctx.SLASH() != null || ctx.MINUS() != null || ctx.PLUS() != null) {
            return literal(ctx);
        }
        throw new UnsupportedOperationException("Unsupported CSS value atom");
    }

    @Override
    public CssFunctionNode visitFunctionCall(CssParser.FunctionCallContext ctx) {
        CssFunctionNode function = new CssFunctionNode(sourceText(ctx), originalLine(ctx.getStart()));
        function.addChild(requiredVisit(ctx.identifier()));
        if (ctx.value() != null) {
            addValueGroups(function, ctx.value());
        }
        return function;
    }

    @Override
    public IdentifierNode visitIdentifier(CssParser.IdentifierContext ctx) {
        return identifier(ctx.getStart());
    }

    private IdentifierNode identifier(Token token) {
        return new IdentifierNode(sourceText(token, token), originalLine(token));
    }

    private LiteralNode literal(ParserRuleContext ctx) {
        return new LiteralNode(sourceText(ctx), originalLine(ctx.getStart()));
    }

    private ASTNode requiredVisit(ParseTree tree) {
        Objects.requireNonNull(tree, "missing required CSS context");
        ASTNode result = visit(tree);
        if (result == null) {
            throw new IllegalStateException("Missing AST for " + tree.getClass().getSimpleName());
        }
        return result;
    }

    private void rejectRecoveredSyntax(ParseTree tree) {
        if (tree instanceof ErrorNode
                || (tree instanceof ParserRuleContext context && context.exception != null)) {
            throw new IllegalArgumentException("Recovered CSS syntax in " + fileName);
        }
        for (int i = 0; i < tree.getChildCount(); i++) {
            rejectRecoveredSyntax(tree.getChild(i));
        }
    }

    private int originalLine(Token token) {
        return sourceStartLine + token.getLine() - 1;
    }

    private String sourceText(ParserRuleContext ctx) {
        return sourceText(ctx.getStart(), ctx.getStop());
    }

    private String sourceText(Token start, Token stop) {
        if (start.getInputStream() != source || stop.getInputStream() != source) {
            throw new IllegalArgumentException("Expected tokens from the CSS source for " + fileName);
        }
        return sourceSlice(start.getStartIndex(), stop.getStopIndex() + 1);
    }

    /** Both bounds use CharStream indices, including for supplementary characters. */
    private String sourceSlice(int startInclusive, int endExclusive) {
        Objects.checkFromToIndex(startInclusive, endExclusive, source.size());
        if (startInclusive == endExclusive) {
            return "";
        }
        return source.getText(Interval.of(startInclusive, endExclusive - 1));
    }
}
