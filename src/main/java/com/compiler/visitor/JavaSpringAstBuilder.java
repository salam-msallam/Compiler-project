package com.compiler.visitor;

import com.compiler.antlr.java.JavaSpringParser;
import com.compiler.antlr.java.JavaSpringParserBaseVisitor;
import com.compiler.ast.ASTNode;
import com.compiler.ast.IdentifierNode;
import com.compiler.ast.LiteralNode;
import com.compiler.ast.ProgramNode;
import com.compiler.ast.java.AddModelAttributeStatementNode;
import com.compiler.ast.java.AnnotationElementNode;
import com.compiler.ast.java.ArrayAccessExpressionNode;
import com.compiler.ast.java.AssignmentExpressionNode;
import com.compiler.ast.java.AutowiredAnnotationNode;
import com.compiler.ast.java.BinaryExpressionNode;
import com.compiler.ast.java.BlockNode;
import com.compiler.ast.java.CatchClauseNode;
import com.compiler.ast.java.ClassDeclarationNode;
import com.compiler.ast.java.CompilationUnitNode;
import com.compiler.ast.java.ConstructorDeclarationNode;
import com.compiler.ast.java.ControllerAnnotationNode;
import com.compiler.ast.java.ExpressionStatementNode;
import com.compiler.ast.java.FieldAccessExpressionNode;
import com.compiler.ast.java.FieldDeclarationNode;
import com.compiler.ast.java.ForStatementNode;
import com.compiler.ast.java.FormalParameterNode;
import com.compiler.ast.java.GeneralAnnotationNode;
import com.compiler.ast.java.GetMappingAnnotationNode;
import com.compiler.ast.java.IfStatementNode;
import com.compiler.ast.java.ImportDeclarationNode;
import com.compiler.ast.java.InterfaceDeclarationNode;
import com.compiler.ast.java.LocalVariableStatementNode;
import com.compiler.ast.java.MethodCallExpressionNode;
import com.compiler.ast.java.MethodDeclarationNode;
import com.compiler.ast.java.ModelAttributeAnnotationNode;
import com.compiler.ast.java.ObjectCreationExpressionNode;
import com.compiler.ast.java.PackageDeclarationNode;
import com.compiler.ast.java.ParenthesizedExpressionNode;
import com.compiler.ast.java.PostMappingAnnotationNode;
import com.compiler.ast.java.RequestMappingAnnotationNode;
import com.compiler.ast.java.RequestParamAnnotationNode;
import com.compiler.ast.java.ReturnStatementNode;
import com.compiler.ast.java.ReturnViewNode;
import com.compiler.ast.java.SpringAnnotationNode;
import com.compiler.ast.java.SuperExpressionNode;
import com.compiler.ast.java.ThisExpressionNode;
import com.compiler.ast.java.ThrowStatementNode;
import com.compiler.ast.java.TryCatchStatementNode;
import com.compiler.ast.java.TypeDeclarationNode;
import com.compiler.ast.java.UnaryExpressionNode;
import com.compiler.ast.java.VariableDeclaratorNode;
import com.compiler.ast.java.WhileStatementNode;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.tree.TerminalNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Converts a {@code JavaSpringParser.CompilationUnitContext} into the Java/Spring
 * AST hierarchy. The resulting {@link CompilationUnitNode} is meant to be added
 * as a child of a {@link ProgramNode}.
 */
public final class JavaSpringAstBuilder extends JavaSpringParserBaseVisitor<ASTNode> {

    private final String sourceFile;

    /** Creates a builder with no recorded source file name. */
    public JavaSpringAstBuilder() {
        this(null);
    }

    /** Creates a builder that records {@code sourceFile} on the compilation unit. */
    public JavaSpringAstBuilder(String sourceFile) {
        this.sourceFile = sourceFile;
    }

    /** Builds the AST for one parsed compilation unit. */
    public CompilationUnitNode build(JavaSpringParser.CompilationUnitContext ctx) {
        Objects.requireNonNull(ctx, "ctx must not be null");
        return (CompilationUnitNode) visitCompilationUnit(ctx);
    }

    @Override
    public ASTNode visitCompilationUnit(JavaSpringParser.CompilationUnitContext ctx) {
        CompilationUnitNode unit = new CompilationUnitNode(sourceFile, lineOf(ctx));
        addIfNotNull(unit, visitIfPresent(ctx.packageDeclaration()));

        for (JavaSpringParser.ImportDeclarationContext importCtx : ctx.importDeclaration()) {
            addIfNotNull(unit, visit(importCtx));
        }
        for (JavaSpringParser.TypeDeclarationContext typeCtx : ctx.typeDeclaration()) {
            addIfNotNull(unit, visit(typeCtx));
        }
        return unit;
    }

    @Override
    public ASTNode visitPackageDeclaration(JavaSpringParser.PackageDeclarationContext ctx) {
        return new PackageDeclarationNode(ctx.qualifiedName().getText(), lineOf(ctx.PACKAGE()));
    }

    @Override
    public ASTNode visitImportDeclaration(JavaSpringParser.ImportDeclarationContext ctx) {
        return new ImportDeclarationNode(
                ctx.qualifiedName().getText(),
                ctx.STATIC() != null,
                ctx.MUL() != null,
                lineOf(ctx.IMPORT()));
    }

    @Override
    public ASTNode visitQualifiedName(JavaSpringParser.QualifiedNameContext ctx) {
        return new IdentifierNode(ctx.getText(), lineOf(ctx));
    }

    // ==========================================
    // Classes, interfaces and members
    // ==========================================

    @Override
    public ASTNode visitTypeDeclaration(JavaSpringParser.TypeDeclarationContext ctx) {
        List<String> modifiers = new ArrayList<>();
        for (JavaSpringParser.ModifierContext modifier : ctx.modifier()) {
            modifiers.add(modifier.getText());
        }

        TypeDeclarationNode node = new TypeDeclarationNode(modifiers, lineOf(ctx));
        for (JavaSpringParser.AnnotationContext annotation : ctx.annotation()) {
            addIfNotNull(node, visit(annotation));
        }
        if (ctx.classDeclaration() != null) {
            addIfNotNull(node, visit(ctx.classDeclaration()));
        } else if (ctx.interfaceDeclaration() != null) {
            addIfNotNull(node, visit(ctx.interfaceDeclaration()));
        }
        return node;
    }

    @Override
    public ASTNode visitClassDeclaration(JavaSpringParser.ClassDeclarationContext ctx) {
        ClassDeclarationNode node =
                new ClassDeclarationNode(ctx.IDENTIFIER().getText(), lineOf(ctx.CLASS()));
        addClassBodyMembers(node, ctx.classBody());
        return node;
    }

    @Override
    public ASTNode visitInterfaceDeclaration(JavaSpringParser.InterfaceDeclarationContext ctx) {
        InterfaceDeclarationNode node =
                new InterfaceDeclarationNode(ctx.IDENTIFIER().getText(), lineOf(ctx.INTERFACE()));
        addClassBodyMembers(node, ctx.classBody());
        return node;
    }

    private void addClassBodyMembers(
            ASTNode parent, JavaSpringParser.ClassBodyContext body) {
        if (body == null) {
            return;
        }
        for (JavaSpringParser.ClassBodyDeclarationContext declaration : body.classBodyDeclaration()) {
            addIfNotNull(parent, visit(declaration));
        }
    }

    @Override
    public ASTNode visitEmptyDecl(JavaSpringParser.EmptyDeclContext ctx) {
        return null;
    }

    @Override
    public ASTNode visitMemberDecl(JavaSpringParser.MemberDeclContext ctx) {
        List<ASTNode> annotations = new ArrayList<>();
        for (JavaSpringParser.AnnotationContext annotation : ctx.annotation()) {
            addIfNotNull(annotations, visit(annotation));
        }

        JavaSpringParser.MemberDeclarationContext member = ctx.memberDeclaration();
        if (member instanceof JavaSpringParser.FieldMemberContext fieldMember) {
            return buildFieldDeclaration(fieldMember.fieldDeclaration(), annotations);
        }
        if (member instanceof JavaSpringParser.ConstructorMemberContext constructorMember) {
            return buildConstructorDeclaration(constructorMember.constructorDeclaration(), annotations);
        }
        if (member instanceof JavaSpringParser.MethodMemberContext methodMember) {
            return buildMethodDeclaration(methodMember.methodDeclaration(), annotations);
        }
        return null;
    }

    @Override
    public ASTNode visitFieldDeclaration(JavaSpringParser.FieldDeclarationContext ctx) {
        return buildFieldDeclaration(ctx, List.of());
    }

    private FieldDeclarationNode buildFieldDeclaration(
            JavaSpringParser.FieldDeclarationContext ctx, List<ASTNode> annotations) {
        FieldDeclarationNode node =
                new FieldDeclarationNode(ctx.typeType().getText(), lineOf(ctx.typeType()));
        for (ASTNode annotation : annotations) {
            node.addChild(annotation);
        }
        addDeclarators(node, ctx.variableDeclarators());
        return node;
    }

    private void addDeclarators(
            ASTNode parent, JavaSpringParser.VariableDeclaratorsContext declarators) {
        for (JavaSpringParser.VariableDeclaratorContext declarator : declarators.variableDeclarator()) {
            String name = declarator.IDENTIFIER().getText();
            int line = lineOf(declarator.IDENTIFIER());
            VariableDeclaratorNode node = new VariableDeclaratorNode(name, line);
            node.addChild(new IdentifierNode(name, line));
            if (declarator.expression() != null) {
                addIfNotNull(node, visit(declarator.expression()));
            }
            parent.addChild(node);
        }
    }

    @Override
    public ASTNode visitConstructorDeclaration(
            JavaSpringParser.ConstructorDeclarationContext ctx) {
        return buildConstructorDeclaration(ctx, List.of());
    }

    private ConstructorDeclarationNode buildConstructorDeclaration(
            JavaSpringParser.ConstructorDeclarationContext ctx, List<ASTNode> annotations) {
        ConstructorDeclarationNode node =
                new ConstructorDeclarationNode(ctx.IDENTIFIER().getText(), lineOf(ctx.IDENTIFIER()));
        for (ASTNode annotation : annotations) {
            node.addChild(annotation);
        }
        addFormalParameters(node, ctx.formalParameterList());
        addIfNotNull(node, visitIfPresent(ctx.block()));
        return node;
    }

    @Override
    public ASTNode visitMethodDeclaration(JavaSpringParser.MethodDeclarationContext ctx) {
        return buildMethodDeclaration(ctx, List.of());
    }

    private MethodDeclarationNode buildMethodDeclaration(
            JavaSpringParser.MethodDeclarationContext ctx, List<ASTNode> annotations) {
        String methodName = ctx.IDENTIFIER() != null
                ? ctx.IDENTIFIER().getText()
                : ctx.ADD_ATTRIBUTE().getText();
        String returnType = ctx.VOID() != null ? ctx.VOID().getText() : ctx.typeType().getText();
        int line = ctx.IDENTIFIER() != null
                ? lineOf(ctx.IDENTIFIER())
                : lineOf(ctx.ADD_ATTRIBUTE());

        MethodDeclarationNode node = new MethodDeclarationNode(methodName, returnType, line);
        for (ASTNode annotation : annotations) {
            node.addChild(annotation);
        }
        addFormalParameters(node, ctx.formalParameterList());
        addIfNotNull(node, visitIfPresent(ctx.block()));
        return node;
    }

    private void addFormalParameters(
            ASTNode parent, JavaSpringParser.FormalParameterListContext parameters) {
        if (parameters == null) {
            return;
        }
        for (JavaSpringParser.FormalParameterContext parameter : parameters.formalParameter()) {
            parent.addChild(buildFormalParameter(parameter));
        }
    }

    private FormalParameterNode buildFormalParameter(
            JavaSpringParser.FormalParameterContext ctx) {
        FormalParameterNode node = new FormalParameterNode(
                ctx.typeType().getText(),
                ctx.IDENTIFIER().getText(),
                lineOf(ctx.IDENTIFIER()));
        for (JavaSpringParser.AnnotationContext annotation : ctx.annotation()) {
            addIfNotNull(node, visit(annotation));
        }
        return node;
    }

    // ==========================================
    // Annotations
    // ==========================================

    @Override
    public ASTNode visitSpringAnno(JavaSpringParser.SpringAnnoContext ctx) {
        String argumentText = textOf(ctx.annotationElement());
        int line = lineOf(ctx.AT());
        JavaSpringParser.SpringAnnotationNameContext name = ctx.springAnnotationName();
        SpringAnnotationNode node;

        if (name instanceof JavaSpringParser.ControllerAnnoContext) {
            node = new ControllerAnnotationNode(argumentText, line);
        } else if (name instanceof JavaSpringParser.GetMappingAnnoContext) {
            node = new GetMappingAnnotationNode(argumentText, line);
        } else if (name instanceof JavaSpringParser.PostMappingAnnoContext) {
            node = new PostMappingAnnotationNode(argumentText, line);
        } else if (name instanceof JavaSpringParser.RequestMappingAnnoContext) {
            node = new RequestMappingAnnotationNode(argumentText, line);
        } else if (name instanceof JavaSpringParser.RequestParamAnnoContext) {
            node = new RequestParamAnnotationNode(argumentText, line);
        } else if (name instanceof JavaSpringParser.ModelAttributeAnnoContext) {
            node = new ModelAttributeAnnotationNode(argumentText, line);
        } else if (name instanceof JavaSpringParser.AutowiredAnnoContext) {
            node = new AutowiredAnnotationNode(line);
        } else {
            return null;
        }

        addAnnotationElements(node, ctx.annotationElement());
        return node;
    }

    @Override
    public ASTNode visitGeneralAnno(JavaSpringParser.GeneralAnnoContext ctx) {
        GeneralAnnotationNode node = new GeneralAnnotationNode(
                ctx.qualifiedName().getText(), textOf(ctx.annotationElement()), lineOf(ctx.AT()));
        addAnnotationElements(node, ctx.annotationElement());
        return node;
    }

    private void addAnnotationElements(
            ASTNode parent, JavaSpringParser.AnnotationElementContext element) {
        if (element == null || element.elementValuePairs() == null) {
            return;
        }
        for (JavaSpringParser.ElementValuePairContext pair
                : element.elementValuePairs().elementValuePair()) {
            parent.addChild(new AnnotationElementNode(
                    pair.IDENTIFIER().getText(),
                    pair.elementValue().getText(),
                    lineOf(pair.IDENTIFIER())));
        }
    }

    // ==========================================
    // Blocks and statements
    // ==========================================

    @Override
    public ASTNode visitBlock(JavaSpringParser.BlockContext ctx) {
        BlockNode node = new BlockNode(lineOf(ctx.LBRACE()));
        for (JavaSpringParser.BlockStatementContext statement : ctx.blockStatement()) {
            addIfNotNull(node, visit(statement));
        }
        return node;
    }

    @Override
    public ASTNode visitLocalVarStmt(JavaSpringParser.LocalVarStmtContext ctx) {
        JavaSpringParser.LocalVariableDeclarationContext declaration =
                ctx.localVariableDeclaration();
        LocalVariableStatementNode node = new LocalVariableStatementNode(
                declaration.typeType().getText(), lineOf(declaration.typeType()));
        addDeclarators(node, declaration.variableDeclarators());
        return node;
    }

    @Override
    public ASTNode visitGeneralStmt(JavaSpringParser.GeneralStmtContext ctx) {
        return visit(ctx.statement());
    }

    @Override
    public ASTNode visitBlockStmt(JavaSpringParser.BlockStmtContext ctx) {
        return visit(ctx.block());
    }

    @Override
    public ASTNode visitIfStmt(JavaSpringParser.IfStmtContext ctx) {
        IfStatementNode node = new IfStatementNode(lineOf(ctx.IF()));
        addIfNotNull(node, visit(ctx.expression()));
        for (JavaSpringParser.StatementContext statement : ctx.statement()) {
            addIfNotNull(node, visit(statement));
        }
        return node;
    }

    @Override
    public ASTNode visitForStmt(JavaSpringParser.ForStmtContext ctx) {
        ForStatementNode node = new ForStatementNode(lineOf(ctx.FOR()));
        JavaSpringParser.ForControlContext control = ctx.forControl();

        if (control instanceof JavaSpringParser.EnhancedForCtrlContext enhanced) {
            JavaSpringParser.ForEnhancedControlContext enhancedControl =
                    enhanced.forEnhancedControl();
            LocalVariableStatementNode variable = new LocalVariableStatementNode(
                    enhancedControl.typeType().getText(), lineOf(enhancedControl.typeType()));
            String name = enhancedControl.IDENTIFIER().getText();
            int line = lineOf(enhancedControl.IDENTIFIER());
            VariableDeclaratorNode declarator = new VariableDeclaratorNode(name, line);
            declarator.addChild(new IdentifierNode(name, line));
            variable.addChild(declarator);
            node.addChild(variable);
            addIfNotNull(node, visit(enhancedControl.expression()));
        } else if (control instanceof JavaSpringParser.TraditionalForCtrlContext traditional) {
            if (traditional.forInit() != null) {
                JavaSpringParser.ForInitContext init = traditional.forInit();
                if (init.localVariableDeclaration() != null) {
                    JavaSpringParser.LocalVariableDeclarationContext declaration =
                            init.localVariableDeclaration();
                    LocalVariableStatementNode variable = new LocalVariableStatementNode(
                            declaration.typeType().getText(), lineOf(declaration.typeType()));
                    addDeclarators(variable, declaration.variableDeclarators());
                    node.addChild(variable);
                } else {
                    addExpressions(node, init.expressionList());
                }
            }
            addIfNotNull(node, visitIfPresent(traditional.expression()));
            addExpressions(node, traditional.expressionList());
        }

        addIfNotNull(node, visit(ctx.statement()));
        return node;
    }

    @Override
    public ASTNode visitWhileStmt(JavaSpringParser.WhileStmtContext ctx) {
        WhileStatementNode node = new WhileStatementNode(lineOf(ctx.WHILE()));
        addIfNotNull(node, visit(ctx.expression()));
        addIfNotNull(node, visit(ctx.statement()));
        return node;
    }

    @Override
    public ASTNode visitTryCatchStmt(JavaSpringParser.TryCatchStmtContext ctx) {
        TryCatchStatementNode node = new TryCatchStatementNode(lineOf(ctx.TRY()));
        addIfNotNull(node, visit(ctx.block(0)));

        for (int i = 0; i < ctx.formalParameter().size(); i++) {
            JavaSpringParser.FormalParameterContext parameter = ctx.formalParameter(i);
            CatchClauseNode clause = new CatchClauseNode(
                    parameter.typeType().getText(),
                    parameter.IDENTIFIER().getText(),
                    lineOf(ctx.CATCH(i)));
            addIfNotNull(clause, visit(ctx.block(i + 1)));
            node.addChild(clause);
        }
        return node;
    }

    @Override
    public ASTNode visitAddModelAttributeStmt(
            JavaSpringParser.AddModelAttributeStmtContext ctx) {
        String receiverText = ctx.expression(0).getText();
        String rawKey = ctx.expression(1).getText();
        String valueText = ctx.expression(2).getText();
        AddModelAttributeStatementNode node = new AddModelAttributeStatementNode(
                receiverText, unquote(rawKey), valueText, lineOf(ctx.expression(0)));

        addIfNotNull(node, visit(ctx.expression(0)));
        node.addChild(new LiteralNode(rawKey, lineOf(ctx.expression(1))));
        addIfNotNull(node, visit(ctx.expression(2)));
        return node;
    }

    @Override
    public ASTNode visitReturnViewStmt(JavaSpringParser.ReturnViewStmtContext ctx) {
        String rawView = ctx.STRING_LITERAL().getText();
        ReturnViewNode node = new ReturnViewNode(unquote(rawView), lineOf(ctx.RETURN()));
        node.addChild(new LiteralNode(rawView, lineOf(ctx.STRING_LITERAL())));
        return node;
    }

    @Override
    public ASTNode visitReturnStmt(JavaSpringParser.ReturnStmtContext ctx) {
        ReturnStatementNode node = new ReturnStatementNode(
                ctx.expression() == null ? "" : ctx.expression().getText(), lineOf(ctx.RETURN()));
        addIfNotNull(node, visitIfPresent(ctx.expression()));
        return node;
    }

    @Override
    public ASTNode visitThrowStmt(JavaSpringParser.ThrowStmtContext ctx) {
        ThrowStatementNode node = new ThrowStatementNode(
                ctx.expression().getText(), lineOf(ctx.THROW()));
        addIfNotNull(node, visit(ctx.expression()));
        return node;
    }

    @Override
    public ASTNode visitExprStmt(JavaSpringParser.ExprStmtContext ctx) {
        ExpressionStatementNode node = new ExpressionStatementNode(
                ctx.expression().getText(), lineOf(ctx.expression()));
        addIfNotNull(node, visit(ctx.expression()));
        return node;
    }

    @Override
    public ASTNode visitEmptyStmt(JavaSpringParser.EmptyStmtContext ctx) {
        return null;
    }

    // ==========================================
    // Expressions
    // ==========================================

    @Override
    public ASTNode visitPrimaryExpr(JavaSpringParser.PrimaryExprContext ctx) {
        return visit(ctx.primary());
    }

    @Override
    public ASTNode visitLiteralExpr(JavaSpringParser.LiteralExprContext ctx) {
        return new LiteralNode(ctx.literal().getText(), lineOf(ctx.literal()));
    }

    @Override
    public ASTNode visitIdentifierExpr(JavaSpringParser.IdentifierExprContext ctx) {
        return new IdentifierNode(ctx.IDENTIFIER().getText(), lineOf(ctx.IDENTIFIER()));
    }

    @Override
    public ASTNode visitParenExpr(JavaSpringParser.ParenExprContext ctx) {
        ParenthesizedExpressionNode node = new ParenthesizedExpressionNode(lineOf(ctx.LPAREN()));
        addIfNotNull(node, visit(ctx.expression()));
        return node;
    }

    @Override
    public ASTNode visitThisExpr(JavaSpringParser.ThisExprContext ctx) {
        return new ThisExpressionNode(lineOf(ctx.THIS()));
    }

    @Override
    public ASTNode visitSuperExpr(JavaSpringParser.SuperExprContext ctx) {
        return new SuperExpressionNode(lineOf(ctx.SUPER()));
    }

    @Override
    public ASTNode visitFieldAccessExpr(JavaSpringParser.FieldAccessExprContext ctx) {
        FieldAccessExpressionNode node = new FieldAccessExpressionNode(
                ctx.IDENTIFIER().getText(), lineOf(ctx.IDENTIFIER()));
        addIfNotNull(node, visit(ctx.expression()));
        return node;
    }

    @Override
    public ASTNode visitMethodCallExpr(JavaSpringParser.MethodCallExprContext ctx) {
        String callee = ctx.IDENTIFIER() != null
                ? ctx.IDENTIFIER().getText()
                : ctx.ADD_ATTRIBUTE().getText();
        MethodCallExpressionNode node = new MethodCallExpressionNode(
                callee, emptyTextOf(ctx.expressionList()), lineOf(ctx));
        addIfNotNull(node, visit(ctx.expression()));
        addExpressions(node, ctx.expressionList());
        return node;
    }

    @Override
    public ASTNode visitDirectMethodCallExpr(
            JavaSpringParser.DirectMethodCallExprContext ctx) {
        String callee = ctx.IDENTIFIER() != null
                ? ctx.IDENTIFIER().getText()
                : ctx.ADD_ATTRIBUTE().getText();
        MethodCallExpressionNode node = new MethodCallExpressionNode(
                callee, emptyTextOf(ctx.expressionList()), lineOf(ctx));
        addExpressions(node, ctx.expressionList());
        return node;
    }

    @Override
    public ASTNode visitObjectCreationExpr(JavaSpringParser.ObjectCreationExprContext ctx) {
        ObjectCreationExpressionNode node = new ObjectCreationExpressionNode(
                ctx.classOrInterfaceType().getText(), lineOf(ctx.NEW()));
        addExpressions(node, ctx.expressionList());
        return node;
    }

    @Override
    public ASTNode visitArrayAccessExpr(JavaSpringParser.ArrayAccessExprContext ctx) {
        ArrayAccessExpressionNode node = new ArrayAccessExpressionNode(lineOf(ctx));
        addIfNotNull(node, visit(ctx.expression(0)));
        addIfNotNull(node, visit(ctx.expression(1)));
        return node;
    }

    @Override
    public ASTNode visitPrefixExpr(JavaSpringParser.PrefixExprContext ctx) {
        String operator;
        if (ctx.ADD() != null) {
            operator = "+";
        } else if (ctx.SUB() != null) {
            operator = "-";
        } else if (ctx.INC() != null) {
            operator = "++";
        } else if (ctx.DEC() != null) {
            operator = "--";
        } else {
            operator = "!";
        }
        UnaryExpressionNode node = new UnaryExpressionNode(operator, lineOf(ctx));
        addIfNotNull(node, visit(ctx.expression()));
        return node;
    }

    @Override
    public ASTNode visitPostfixExpr(JavaSpringParser.PostfixExprContext ctx) {
        UnaryExpressionNode node = new UnaryExpressionNode(
                ctx.INC() != null ? "++" : "--", lineOf(ctx));
        addIfNotNull(node, visit(ctx.expression()));
        return node;
    }

    @Override
    public ASTNode visitMultiplicativeExpr(JavaSpringParser.MultiplicativeExprContext ctx) {
        String operator = ctx.MUL() != null ? "*" : (ctx.DIV() != null ? "/" : "%");
        return buildBinaryExpression(operator, ctx.expression(0), ctx.expression(1), lineOf(ctx));
    }

    @Override
    public ASTNode visitAdditiveExpr(JavaSpringParser.AdditiveExprContext ctx) {
        return buildBinaryExpression(
                ctx.ADD() != null ? "+" : "-", ctx.expression(0), ctx.expression(1), lineOf(ctx));
    }

    @Override
    public ASTNode visitRelationalExpr(JavaSpringParser.RelationalExprContext ctx) {
        String operator;
        if (ctx.LE() != null) {
            operator = "<=";
        } else if (ctx.GE() != null) {
            operator = ">=";
        } else if (ctx.GT() != null) {
            operator = ">";
        } else {
            operator = "<";
        }
        return buildBinaryExpression(operator, ctx.expression(0), ctx.expression(1), lineOf(ctx));
    }

    @Override
    public ASTNode visitEqualityExpr(JavaSpringParser.EqualityExprContext ctx) {
        return buildBinaryExpression(
                ctx.EQ() != null ? "==" : "!=",
                ctx.expression(0),
                ctx.expression(1),
                lineOf(ctx));
    }

    @Override
    public ASTNode visitLogicalAndExpr(JavaSpringParser.LogicalAndExprContext ctx) {
        return buildBinaryExpression("&&", ctx.expression(0), ctx.expression(1), lineOf(ctx));
    }

    @Override
    public ASTNode visitLogicalOrExpr(JavaSpringParser.LogicalOrExprContext ctx) {
        return buildBinaryExpression("||", ctx.expression(0), ctx.expression(1), lineOf(ctx));
    }

    @Override
    public ASTNode visitAssignmentExpr(JavaSpringParser.AssignmentExprContext ctx) {
        String operator;
        if (ctx.ASSIGN() != null) {
            operator = "=";
        } else if (ctx.ADD_ASSIGN() != null) {
            operator = "+=";
        } else if (ctx.SUB_ASSIGN() != null) {
            operator = "-=";
        } else if (ctx.MUL_ASSIGN() != null) {
            operator = "*=";
        } else {
            operator = "/=";
        }
        AssignmentExpressionNode node = new AssignmentExpressionNode(operator, lineOf(ctx));
        addIfNotNull(node, visit(ctx.expression(0)));
        addIfNotNull(node, visit(ctx.expression(1)));
        return node;
    }

    private ASTNode buildBinaryExpression(
            String operator,
            JavaSpringParser.ExpressionContext left,
            JavaSpringParser.ExpressionContext right,
            int line) {
        BinaryExpressionNode node = new BinaryExpressionNode(operator, line);
        addIfNotNull(node, visit(left));
        addIfNotNull(node, visit(right));
        return node;
    }

    private void addExpressions(
            ASTNode parent, JavaSpringParser.ExpressionListContext expressions) {
        if (expressions == null) {
            return;
        }
        for (JavaSpringParser.ExpressionContext expression : expressions.expression()) {
            addIfNotNull(parent, visit(expression));
        }
    }

    // ==========================================
    // Helpers
    // ==========================================

    private ASTNode visitIfPresent(ParserRuleContext ctx) {
        return ctx == null ? null : visit(ctx);
    }

    private static void addIfNotNull(ASTNode parent, ASTNode child) {
        if (child != null) {
            parent.addChild(child);
        }
    }

    private static void addIfNotNull(List<ASTNode> target, ASTNode child) {
        if (child != null) {
            target.add(child);
        }
    }

    private static String textOf(ParserRuleContext ctx) {
        return ctx == null ? null : ctx.getText();
    }

    private static String emptyTextOf(ParserRuleContext ctx) {
        return ctx == null ? "" : ctx.getText();
    }

    private static int lineOf(ParserRuleContext ctx) {
        return ctx.getStart().getLine();
    }

    private static int lineOf(TerminalNode token) {
        return token.getSymbol().getLine();
    }

    private static String unquote(String text) {
        if (text != null && text.length() >= 2
                && text.startsWith("\"") && text.endsWith("\"")) {
            return text.substring(1, text.length() - 1);
        }
        return text;
    }
}
