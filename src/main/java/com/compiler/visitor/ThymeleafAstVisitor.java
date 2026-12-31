package com.compiler.visitor;

import com.compiler.antlr.thymeleaf.ThymeleafParser;
import com.compiler.antlr.thymeleaf.ThymeleafParserBaseVisitor;
import com.compiler.ast.ASTNode;
import com.compiler.ast.IdentifierNode;
import com.compiler.ast.LiteralNode;
import com.compiler.ast.template.AssignmentNode;
import com.compiler.ast.template.BinaryExprNode;
import com.compiler.ast.template.ConditionalExprNode;
import com.compiler.ast.template.EachNode;
import com.compiler.ast.template.FragmentExprNode;
import com.compiler.ast.template.IndexAccessNode;
import com.compiler.ast.template.LinkExprNode;
import com.compiler.ast.template.LiteralSubstNode;
import com.compiler.ast.template.MemberAccessNode;
import com.compiler.ast.template.MessageExprNode;
import com.compiler.ast.template.MethodCallNode;
import com.compiler.ast.template.NoOpNode;
import com.compiler.ast.template.PathVariableNode;
import com.compiler.ast.template.SelectionExprNode;
import com.compiler.ast.template.SpecialRefNode;
import com.compiler.ast.template.TypeExprNode;
import com.compiler.ast.template.UnaryExprNode;
import com.compiler.ast.template.VariableExprNode;
import java.util.List;
import java.util.Objects;
import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.misc.Interval;
import org.antlr.v4.runtime.tree.ErrorNode;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.RuleNode;

/** Builds Thymeleaf AST nodes from successfully parsed input. */
public final class ThymeleafAstVisitor extends ThymeleafParserBaseVisitor<ASTNode> {

    private final CharStream source;
    private final int valueStartLine;

    public ThymeleafAstVisitor(CharStream source) {
        this(source, 1);
    }

    /** Use the lexer's original stream and the source line where its value starts. */
    public ThymeleafAstVisitor(CharStream source, int valueStartLine) {
        this.source = Objects.requireNonNull(source, "source must not be null");
        if (valueStartLine < 1) {
            throw new IllegalArgumentException("valueStartLine must be at least one");
        }
        this.valueStartLine = valueStartLine;
    }

    /**
     * Builds the roots for one parsed attribute value without parsing it again.
     * The caller must check both lexer and parser errors before calling this method.
     * Recovery markers cannot reveal every error, particularly skipped lexer input.
     *
     * @param entry complete exprAttr, eachAttr, withAttr or fragmentAttr tree
     *              parsed from the same CharStream supplied to this visitor
     * @return an unmodifiable list of one or more assignment nodes in source order
     *         for withAttr, or exactly one expression, iteration or fragment otherwise
     * @throws NullPointerException if entry is null
     * @throws IllegalArgumentException for another rule, a different source,
     *         a missing EOF or a tree containing syntax recovery markers
     */
    public List<ASTNode> buildAttributeNodes(ParserRuleContext entry) {
        Objects.requireNonNull(entry, "entry must not be null");
        if (!(entry instanceof ThymeleafParser.ExprAttrContext
                || entry instanceof ThymeleafParser.EachAttrContext
                || entry instanceof ThymeleafParser.WithAttrContext
                || entry instanceof ThymeleafParser.FragmentAttrContext)) {
            throw new IllegalArgumentException("Unsupported attribute entry: "
                    + entry.getClass().getSimpleName());
        }
        if (entry.getStart() == null || entry.getStart().getInputStream() != source
                || entry.getToken(Token.EOF, 0) == null) {
            throw new IllegalArgumentException("Expected a complete entry from the visitor's source");
        }
        rejectRecoveredSyntax(entry);
        if (entry instanceof ThymeleafParser.WithAttrContext with) {
            return buildAssignments(with);
        }
        return List.of(requiredVisit(entry));
    }

    private void rejectRecoveredSyntax(ParseTree tree) {
        if (tree instanceof ErrorNode
                || (tree instanceof ParserRuleContext context && context.exception != null)) {
            throw new IllegalArgumentException("Cannot build an AST from recovered syntax");
        }
        for (int i = 0; i < tree.getChildCount(); i++) {
            rejectRecoveredSyntax(tree.getChild(i));
        }
    }

    /** Unimplemented rules must never silently return only their last child. */
    @Override
    public ASTNode visitChildren(RuleNode node) {
        throw new UnsupportedOperationException(
                "Unsupported Thymeleaf context: " + node.getClass().getSimpleName());
    }

    @Override
    public ASTNode visitExprAttr(ThymeleafParser.ExprAttrContext ctx) {
        return requiredVisit(ctx.expr());
    }

    @Override
    public EachNode visitEachAttr(ThymeleafParser.EachAttrContext ctx) {
        EachNode each = new EachNode(originalLine(ctx.word(0).getStart()));
        each.addChild(visitWord(ctx.word(0)));
        if (ctx.word(1) != null) {
            each.addChild(visitWord(ctx.word(1)));
        }
        each.addChild(requiredVisit(ctx.expr()));
        return each;
    }

    @Override
    public ASTNode visitVariableAlt(ThymeleafParser.VariableAltContext ctx) {
        return requiredVisit(ctx.variableExpr());
    }

    @Override
    public VariableExprNode visitVariableExpr(ThymeleafParser.VariableExprContext ctx) {
        VariableExprNode variable = new VariableExprNode(originalLine(ctx.getStart()));
        variable.addChild(requiredVisit(ctx.expr()));
        return variable;
    }

    @Override
    public ASTNode visitSelectionAlt(ThymeleafParser.SelectionAltContext ctx) {
        return requiredVisit(ctx.selectionExpr());
    }

    @Override
    public SelectionExprNode visitSelectionExpr(ThymeleafParser.SelectionExprContext ctx) {
        SelectionExprNode selection = new SelectionExprNode(originalLine(ctx.getStart()));
        selection.addChild(requiredVisit(ctx.expr()));
        return selection;
    }

    @Override
    public ASTNode visitParenExpr(ThymeleafParser.ParenExprContext ctx) {
        return requiredVisit(ctx.expr());
    }

    @Override
    public MemberAccessNode visitMemberAccess(ThymeleafParser.MemberAccessContext ctx) {
        MemberAccessNode access = new MemberAccessNode(false, originalLine(ctx.DOT().getSymbol()));
        access.addChild(requiredVisit(ctx.expr()));
        access.addChild(visitWord(ctx.word()));
        return access;
    }

    @Override
    public MemberAccessNode visitSafeMemberAccess(ThymeleafParser.SafeMemberAccessContext ctx) {
        MemberAccessNode access = new MemberAccessNode(true, originalLine(ctx.SAFE_NAV().getSymbol()));
        access.addChild(requiredVisit(ctx.expr()));
        access.addChild(visitWord(ctx.word()));
        return access;
    }

    @Override
    public MethodCallNode visitMethodCall(ThymeleafParser.MethodCallContext ctx) {
        return buildMethodCall(ctx.expr(), ctx.word(), ctx.args(), false);
    }

    @Override
    public MethodCallNode visitSafeMethodCall(ThymeleafParser.SafeMethodCallContext ctx) {
        return buildMethodCall(ctx.expr(), ctx.word(), ctx.args(), true);
    }

    private MethodCallNode buildMethodCall(ThymeleafParser.ExprContext target,
                                           ThymeleafParser.WordContext name,
                                           ThymeleafParser.ArgsContext args,
                                           boolean safe) {
        MethodCallNode call = new MethodCallNode(safe, originalLine(name.getStart()));
        call.addChild(requiredVisit(target));
        call.addChild(visitWord(name));
        addArguments(call, args);
        return call;
    }

    private void addArguments(ASTNode parent, ThymeleafParser.ArgsContext args) {
        if (args != null) {
            for (ThymeleafParser.ExprContext argument : args.expr()) {
                parent.addChild(requiredVisit(argument));
            }
        }
    }

    @Override
    public IndexAccessNode visitIndexAccess(ThymeleafParser.IndexAccessContext ctx) {
        IndexAccessNode access = new IndexAccessNode(originalLine(ctx.LBRACK().getSymbol()));
        access.addChild(requiredVisit(ctx.expr(0)));
        access.addChild(requiredVisit(ctx.expr(1)));
        return access;
    }

    @Override
    public IdentifierNode visitVarRef(ThymeleafParser.VarRefContext ctx) {
        return identifier(ctx.IDENTIFIER().getSymbol());
    }

    @Override
    public IdentifierNode visitWord(ThymeleafParser.WordContext ctx) {
        return identifier(ctx.getStart());
    }

    @Override
    public LiteralNode visitStringLit(ThymeleafParser.StringLitContext ctx) {
        return literal(ctx.getStart());
    }

    @Override
    public LiteralNode visitIntLit(ThymeleafParser.IntLitContext ctx) {
        return literal(ctx.getStart());
    }

    @Override
    public LiteralNode visitDecimalLit(ThymeleafParser.DecimalLitContext ctx) {
        return literal(ctx.getStart());
    }

    @Override
    public LiteralNode visitBoolLit(ThymeleafParser.BoolLitContext ctx) {
        return literal(ctx.getStart());
    }

    @Override
    public LiteralNode visitNullLit(ThymeleafParser.NullLitContext ctx) {
        return literal(ctx.getStart());
    }

    @Override
    public UnaryExprNode visitUnaryExpr(ThymeleafParser.UnaryExprContext ctx) {
        UnaryExprNode unary = new UnaryExprNode(ctx.op.getText(), originalLine(ctx.op));
        unary.addChild(requiredVisit(ctx.expr()));
        return unary;
    }

    @Override
    public BinaryExprNode visitMulDivExpr(ThymeleafParser.MulDivExprContext ctx) {
        return buildBinary(ctx.op, ctx.expr(0), ctx.expr(1));
    }

    @Override
    public BinaryExprNode visitAddSubExpr(ThymeleafParser.AddSubExprContext ctx) {
        return buildBinary(ctx.op, ctx.expr(0), ctx.expr(1));
    }

    @Override
    public BinaryExprNode visitRelationalExpr(ThymeleafParser.RelationalExprContext ctx) {
        return buildBinary(ctx.op, ctx.expr(0), ctx.expr(1));
    }

    @Override
    public BinaryExprNode visitEqualityExpr(ThymeleafParser.EqualityExprContext ctx) {
        return buildBinary(ctx.op, ctx.expr(0), ctx.expr(1));
    }

    @Override
    public BinaryExprNode visitAndExpr(ThymeleafParser.AndExprContext ctx) {
        return buildBinary(ctx.AND().getSymbol(), ctx.expr(0), ctx.expr(1));
    }

    @Override
    public BinaryExprNode visitOrExpr(ThymeleafParser.OrExprContext ctx) {
        return buildBinary(ctx.OR().getSymbol(), ctx.expr(0), ctx.expr(1));
    }

    private BinaryExprNode buildBinary(Token operator,
                                       ThymeleafParser.ExprContext left,
                                       ThymeleafParser.ExprContext right) {
        BinaryExprNode binary = new BinaryExprNode(operator.getText(), originalLine(operator));
        binary.addChild(requiredVisit(left));
        binary.addChild(requiredVisit(right));
        return binary;
    }

    @Override
    public ConditionalExprNode visitTernaryExpr(ThymeleafParser.TernaryExprContext ctx) {
        ConditionalExprNode conditional = new ConditionalExprNode(
                "? :", originalLine(ctx.QUESTION().getSymbol()));
        conditional.addChild(requiredVisit(ctx.expr(0)));
        conditional.addChild(requiredVisit(ctx.expr(1)));
        conditional.addChild(requiredVisit(ctx.expr(2)));
        return conditional;
    }

    @Override
    public ConditionalExprNode visitIfThenExpr(ThymeleafParser.IfThenExprContext ctx) {
        ConditionalExprNode conditional = new ConditionalExprNode(
                "?", originalLine(ctx.QUESTION().getSymbol()));
        conditional.addChild(requiredVisit(ctx.expr(0)));
        conditional.addChild(requiredVisit(ctx.expr(1)));
        return conditional;
    }

    @Override
    public ConditionalExprNode visitElvisExpr(ThymeleafParser.ElvisExprContext ctx) {
        ConditionalExprNode conditional = new ConditionalExprNode(
                "?:", originalLine(ctx.ELVIS().getSymbol()));
        conditional.addChild(requiredVisit(ctx.expr(0)));
        conditional.addChild(requiredVisit(ctx.expr(1)));
        return conditional;
    }

    @Override
    public ASTNode visitLinkAlt(ThymeleafParser.LinkAltContext ctx) {
        return requiredVisit(ctx.linkExpr());
    }

    @Override
    public LinkExprNode visitLinkExpr(ThymeleafParser.LinkExprContext ctx) {
        ThymeleafParser.UrlPathContext path = ctx.urlPath();
        LinkExprNode link = new LinkExprNode(
                sourceText(path.getStart(), path.getStop()), originalLine(ctx.getStart()));

        // Static parts are already preserved in the path string.
        for (ThymeleafParser.UrlPartContext part : path.urlPart()) {
            if (part.variableExpr() != null) {
                link.addChild(requiredVisit(part.variableExpr()));
            } else if (part.pathVar() != null) {
                link.addChild(visitPathVar(part.pathVar()));
            }
        }
        if (ctx.linkParams() != null) {
            for (ThymeleafParser.LinkParamContext param : ctx.linkParams().linkParam()) {
                link.addChild(visitLinkParam(param));
            }
        }
        return link;
    }

    @Override
    public PathVariableNode visitPathVar(ThymeleafParser.PathVarContext ctx) {
        PathVariableNode variable = new PathVariableNode(originalLine(ctx.getStart()));
        variable.addChild(visitWord(ctx.word()));
        return variable;
    }

    @Override
    public AssignmentNode visitLinkParam(ThymeleafParser.LinkParamContext ctx) {
        return buildAssignment(ctx.word(), ctx.expr());
    }

    @Override
    public AssignmentNode visitAssignment(ThymeleafParser.AssignmentContext ctx) {
        return buildAssignment(ctx.word(), ctx.expr());
    }

    private AssignmentNode buildAssignment(ThymeleafParser.WordContext name,
                                           ThymeleafParser.ExprContext value) {
        AssignmentNode assignment = new AssignmentNode(originalLine(name.getStart()));
        assignment.addChild(visitWord(name));
        assignment.addChild(requiredVisit(value));
        return assignment;
    }

    /** A withAttr produces ordered siblings, including repeated names. */
    private List<ASTNode> buildAssignments(ThymeleafParser.WithAttrContext ctx) {
        return ctx.assignment().stream().map(this::requiredVisit).toList();
    }

    @Override
    public ASTNode visitMessageAlt(ThymeleafParser.MessageAltContext ctx) {
        return requiredVisit(ctx.messageExpr());
    }

    @Override
    public MessageExprNode visitMessageExpr(ThymeleafParser.MessageExprContext ctx) {
        MessageExprNode message = new MessageExprNode(
                ctx.messageKey().getText(), originalLine(ctx.getStart()));
        addArguments(message, ctx.args());
        return message;
    }

    @Override
    public ASTNode visitFragmentAttr(ThymeleafParser.FragmentAttrContext ctx) {
        return requiredVisit(ctx.fragmentExpr() != null ? ctx.fragmentExpr() : ctx.fragmentSpec());
    }

    @Override
    public ASTNode visitFragmentAlt(ThymeleafParser.FragmentAltContext ctx) {
        return requiredVisit(ctx.fragmentExpr());
    }

    @Override
    public FragmentExprNode visitFragmentExpr(ThymeleafParser.FragmentExprContext ctx) {
        return buildFragment(ctx.fragmentSpec(), ctx.getStart());
    }

    @Override
    public FragmentExprNode visitFragmentSpec(ThymeleafParser.FragmentSpecContext ctx) {
        return buildFragment(ctx, ctx.getStart());
    }

    private FragmentExprNode buildFragment(ThymeleafParser.FragmentSpecContext spec, Token start) {
        ThymeleafParser.TemplateNameContext template = spec.templateName();
        String templateName = template == null ? null : sourceText(template.getStart(), template.getStop());
        String fragmentName = spec.word() == null ? null : spec.word().getText();
        FragmentExprNode fragment = new FragmentExprNode(
                templateName, fragmentName, originalLine(start));
        addArguments(fragment, spec.args());
        return fragment;
    }

    @Override
    public ASTNode visitLiteralSubstAlt(ThymeleafParser.LiteralSubstAltContext ctx) {
        return requiredVisit(ctx.literalSubst());
    }

    @Override
    public LiteralSubstNode visitLiteralSubst(ThymeleafParser.LiteralSubstContext ctx) {
        Token previous = ctx.PIPE(0).getSymbol();
        LiteralSubstNode substitution = new LiteralSubstNode(originalLine(previous));
        for (ThymeleafParser.SubstPartContext part : ctx.substPart()) {
            // Read static text from the gaps, including whitespace skipped by the lexer.
            if (part.substText() != null) {
                continue;
            }
            addLiteralSegment(substitution, previous, part.getStart());
            substitution.addChild(requiredVisit(part));
            previous = part.getStop();
        }
        addLiteralSegment(substitution, previous, ctx.PIPE(1).getSymbol());
        return substitution;
    }

    private void addLiteralSegment(LiteralSubstNode parent, Token previous, Token next) {
        int start = previous.getStopIndex() + 1;
        int end = next.getStartIndex();
        if (start < end) {
            // The preceding delimiter is always a single '|' or '}', so the gap
            // starts on its line even when the first character is a newline.
            parent.addChild(new LiteralNode(sourceSlice(start, end), originalLine(previous)));
        }
    }

    @Override
    public ASTNode visitSubstPart(ThymeleafParser.SubstPartContext ctx) {
        if (ctx.variableExpr() != null) {
            return requiredVisit(ctx.variableExpr());
        }
        if (ctx.selectionExpr() != null) {
            return requiredVisit(ctx.selectionExpr());
        }
        if (ctx.messageExpr() != null) {
            return requiredVisit(ctx.messageExpr());
        }
        if (ctx.linkExpr() != null) {
            return requiredVisit(ctx.linkExpr());
        }
        throw new UnsupportedOperationException("Static text requires the enclosing substitution");
    }

    @Override
    public SpecialRefNode visitUtilityObject(ThymeleafParser.UtilityObjectContext ctx) {
        return buildSpecialRef(ctx.HASH().getSymbol(), ctx.word());
    }

    @Override
    public SpecialRefNode visitBeanRef(ThymeleafParser.BeanRefContext ctx) {
        return buildSpecialRef(ctx.AT().getSymbol(), ctx.word());
    }

    private SpecialRefNode buildSpecialRef(Token prefix, ThymeleafParser.WordContext name) {
        SpecialRefNode reference = new SpecialRefNode(prefix.getText(), originalLine(prefix));
        reference.addChild(visitWord(name));
        return reference;
    }

    @Override
    public ASTNode visitStaticTypeAlt(ThymeleafParser.StaticTypeAltContext ctx) {
        return requiredVisit(ctx.staticType());
    }

    @Override
    public TypeExprNode visitStaticType(ThymeleafParser.StaticTypeContext ctx) {
        return new TypeExprNode(qualifiedName(ctx.word()), false, originalLine(ctx.getStart()));
    }

    @Override
    public TypeExprNode visitNewObject(ThymeleafParser.NewObjectContext ctx) {
        TypeExprNode creation = new TypeExprNode(
                qualifiedName(ctx.word()), true, originalLine(ctx.getStart()));
        addArguments(creation, ctx.args());
        return creation;
    }

    private String qualifiedName(List<ThymeleafParser.WordContext> words) {
        return String.join(".", words.stream().map(ThymeleafParser.WordContext::getText).toList());
    }

    @Override
    public NoOpNode visitNoOp(ThymeleafParser.NoOpContext ctx) {
        return new NoOpNode(originalLine(ctx.getStart()));
    }

    private IdentifierNode identifier(Token token) {
        return new IdentifierNode(sourceText(token, token), originalLine(token));
    }

    private LiteralNode literal(Token token) {
        return new LiteralNode(sourceText(token, token), originalLine(token));
    }

    private ASTNode requiredVisit(ParseTree tree) {
        Objects.requireNonNull(tree, "missing required Thymeleaf expression");
        ASTNode result = visit(tree);
        if (result == null) {
            throw new IllegalStateException("Missing AST for " + tree.getClass().getSimpleName());
        }
        return result;
    }

    private int originalLine(Token token) {
        return valueStartLine + token.getLine() - 1;
    }

    /** For source positions without a token. ANTLR advances one line per LF. */
    private int originalLineAt(int sourceIndex) {
        String prefix = sourceSlice(0, sourceIndex);
        return valueStartLine + (int) prefix.chars().filter(c -> c == '\n').count();
    }

    private String sourceText(Token start, Token stop) {
        return sourceSlice(start.getStartIndex(), stop.getStopIndex() + 1);
    }

    /** Both bounds are CharStream offsets, including for supplementary characters. */
    private String sourceSlice(int startInclusive, int endExclusive) {
        Objects.checkFromToIndex(startInclusive, endExclusive, source.size());
        if (startInclusive == endExclusive) {
            return "";
        }
        return source.getText(Interval.of(startInclusive, endExclusive - 1));
    }
}
