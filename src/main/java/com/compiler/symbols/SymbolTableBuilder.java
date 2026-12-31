package com.compiler.symbols;

import com.compiler.ast.css.CssSelectorPartNode;
import java.util.function.Function;
import java.util.stream.Collectors;
import com.compiler.ast.template.*;
import com.compiler.ast.java.*;
import com.compiler.ast.*;
import java.util.*;

/** Fills a {@link SymbolTable} by walking a finished AST. */
public final class SymbolTableBuilder {
    /** Objects Thymeleaf provides by itself, so no controller has to pass them. */
    private static final Set<String> BUILT_IN_VARIABLES = Set.of("param", "session", "application");

    private final SymbolTable table = new SymbolTable();
    private final Function<TemplateNode, String> templateName;

    /** Names each template by its file name without ".html". */
    public SymbolTableBuilder() {
        this(t -> t.getFileName().replaceFirst("\\.html$", ""));
    }

    /** Lets the driver give the path under templates/, e.g. "products/list". */
    public SymbolTableBuilder(Function<TemplateNode, String> templateName) {
        this.templateName = templateName;
    }

    public SymbolTable build(ASTNode root) {
        visit(root);
        return table;
    }

    private void visit(ASTNode node) {
        if(node instanceof ClassDeclarationNode c) {
            declareType(node, c.getClassName(), SymbolKind.CLASS);

        } else if(node instanceof InterfaceDeclarationNode i) {
            declareType(node, i.getInterfaceName(), SymbolKind.INTERFACE);

        } else if(node instanceof FieldDeclarationNode f) {
            declareVariables(node, f.getTypeName(), SymbolKind.FIELD);

        } else if(node instanceof LocalVariableStatementNode l) {
            declareVariables(node, l.getTypeName(), SymbolKind.LOCAL);

        } else if(node instanceof MethodDeclarationNode m) {
            declareCallable(node, m.getMethodName(), m.getReturnTypeName(), SymbolKind.METHOD);

        } else if(node instanceof ConstructorDeclarationNode c) {
            declareCallable(node, c.getConstructorName(), c.getConstructorName(), SymbolKind.CONSTRUCTOR);

        } else if(node instanceof AddModelAttributeStatementNode a) {
            declareModelAttribute(a);

        } else if(node instanceof BlockNode) {
            inScope("block@" + node.getLineNumber(), ScopeKind.BLOCK, node, node.getChildren());

        } else if(node instanceof ForStatementNode) {
            inScope("for@" + node.getLineNumber(), ScopeKind.BLOCK, node, node.getChildren());

        } else if(node instanceof CatchClauseNode c) {
            table.enterScope("catch@" + node.getLineNumber(), ScopeKind.BLOCK, node.getLineNumber());
            table.add(new Symbol(c.getExceptionName(), SymbolKind.LOCAL, c.getExceptionType(), node.getLineNumber()));
            node.getChildren().forEach(this::visitBody);
            table.exitScope();

        } else if(node instanceof TemplateNode template) {
            declareTemplate(template);

        } else if(node instanceof ElementNode element) {
            visitElement(element);

        } else if(node instanceof VariableExprNode expression) {
            useVariables(expression.getExpression());

        } else if(node instanceof CssSelectorPartNode part) {
            declareSelectorPart(part);

        } else {
            node.getChildren().forEach(this::visit);
        }
    }

    private void declareTemplate(TemplateNode node) {
        String name = templateName.apply(node);
        table.add(new Symbol(name, SymbolKind.TEMPLATE, "html", node.getLineNumber()));
        inScope(name, ScopeKind.TEMPLATE, node, node.getChildren());
    }

    /** th:each and th:with open scopes that cover the whole element. */
    private void visitElement(ElementNode element) {
        EachNode each = null;
        List<AssignmentNode> locals = new ArrayList<>();
        List<ASTNode> others = new ArrayList<>();
        for(ASTNode child : element.getChildren()) {
            if(child instanceof AttributeNode attribute && attribute.getName().equalsIgnoreCase("th:each")) {
                for(ASTNode value : attribute.getChildren()) {
                    each = (EachNode) value;
                }
            } else if(child instanceof AttributeNode attribute && attribute.getName().equalsIgnoreCase("th:with")) {
                attribute.getChildren().forEach(a -> locals.add((AssignmentNode) a));
            } else {
                others.add(child);
            }
        }

        if(each != null) {
            visit(each.getCollection()); // evaluated before the loop variable exists
            enterLoop(each);
        }
        if(!locals.isEmpty()) {
            table.enterScope("with@" + element.getLineNumber(), ScopeKind.BLOCK, element.getLineNumber());
            for(AssignmentNode local : locals) {
                visit(local.getValue());
                table.add(new Symbol(local.getName().getName(), SymbolKind.TEMPLATE_LOCAL, null, local.getLineNumber()));
            }
        }
        others.forEach(this::visit);
        if(!locals.isEmpty()) {
            table.exitScope();
        }
        if(each != null) {
            table.exitScope();
        }
    }

    private void enterLoop(EachNode each) {
        int line = each.getLineNumber();
        table.enterScope("each@" + line, ScopeKind.LOOP, line);
        String item = each.getIterationVariable().getName();
        table.add(new Symbol(item, SymbolKind.LOOP_VARIABLE, null, line));
        // Without an explicit status variable Thymeleaf creates "<item>Stat".
        String status = each.getStatusVariable() == null ? item + "Stat" : each.getStatusVariable().getName();
        table.add(new Symbol(status, SymbolKind.LOOP_VARIABLE, "IterationStatus", line));
    }

    /** Walks the inside of ${...} and records the root names, not properties or methods. */
    private void useVariables(ASTNode node) {
        if(node instanceof IdentifierNode identifier) {
            useVariable(identifier.getName(), identifier.getLineNumber());

        } else if(node instanceof MemberAccessNode access) {
            useVariables(access.getTarget());

        } else if(node instanceof MethodCallNode call) {
            useVariables(call.getTarget());
            call.getArguments().forEach(this::useVariables);

        } else if(node instanceof AssignmentNode assignment) {
            useVariables(assignment.getValue());

        } else if(!(node instanceof SpecialRefNode || node instanceof PathVariableNode)) {
            node.getChildren().forEach(this::useVariables);
        }
    }

    /**
     * Records a name the template expects from its controller. It is stored in the template scope,
     * even when used inside a loop, so the analyzer finds all of them in one place.
     */
    private void useVariable(String name, int line) {
        if(BUILT_IN_VARIABLES.contains(name) || table.lookup(name, SymbolKind.LOOP_VARIABLE).isPresent()) {
            return;
        }
        Scope scope = table.getCurrentScope();
        while(scope != null && scope.getKind() != ScopeKind.TEMPLATE) {
            scope = scope.getParent();
        }
        if(scope != null && scope.findLocal(name, SymbolKind.Namespace.TEMPLATE_VARIABLE).isEmpty()) {
            scope.put(new Symbol(name, SymbolKind.TEMPLATE_VARIABLE, null, line));
        }
    }

    /** Inside a template this fills the template scope; for a .css file, the global scope. */
    private void declareSelectorPart(CssSelectorPartNode part) {
        CssSelectorPartNode.Kind kind = part.getKind();
        if(kind == CssSelectorPartNode.Kind.CLASS || kind == CssSelectorPartNode.Kind.ID) {
            SymbolKind symbolKind = kind == CssSelectorPartNode.Kind.CLASS ? SymbolKind.CSS_CLASS : SymbolKind.CSS_ID;
            table.addIfAbsent(new Symbol(part.getName().getName(), symbolKind, null, part.getLineNumber()));
        }
        part.getChildren().forEach(this::visit); // e.g. selectors inside :not(...)
    }

    private void declareType(ASTNode node, String name, SymbolKind kind) {
        table.add(new Symbol(name, kind, name, node.getLineNumber()));
        inScope(name, ScopeKind.CLASS, node, node.getChildren());
    }

    private void declareVariables(ASTNode node, String type, SymbolKind kind) {
        for(ASTNode child : node.getChildren()) {
            if(child instanceof VariableDeclaratorNode v) {
                table.add(new Symbol(v.getVariableName(), kind, type, v.getLineNumber()));
                v.getChildren().forEach(this::visit);
            }
        }
    }

    private void declareCallable(ASTNode node, String name, String type, SymbolKind kind) {
        List<FormalParameterNode> parameters = node.getChildren().stream().filter(FormalParameterNode
           .class::isInstance).map(FormalParameterNode.class::cast).toList();
        String signature = name + parameters.stream().map(FormalParameterNode::getTypeName)
          .collect(Collectors.joining(",", "(", ")"));

        table.add(new Symbol(name, kind, type, node.getLineNumber(), signature));
        table.enterScope(signature, ScopeKind.METHOD, node.getLineNumber());
        for(FormalParameterNode p : parameters) {
            table.add(new Symbol(p.getParameterName(), SymbolKind.PARAMETER, p.getTypeName(), p.getLineNumber()));
            declareAnnotatedAttribute(p);
        }
        // The method body shares the method scope, so it cannot re-declare a parameter.
        node.getChildren().stream().filter(BlockNode.class::isInstance).forEach(this::visitBody);
        table.exitScope();
    }

    /** Visits a block's statements without opening another scope for it. */
    private void visitBody(ASTNode node) {
        if(node instanceof BlockNode) {
            node.getChildren().forEach(this::visit);
        } else {
            visit(node);
        }
    }

    /** {@code @ModelAttribute("product") Product p} also exposes "product" to the template. */
    private void declareAnnotatedAttribute(FormalParameterNode parameter) {
        for(ASTNode child : parameter.getChildren()) {
            if(child instanceof ModelAttributeAnnotationNode annotation) {
                String type = parameter.getTypeName();
                String name = annotationName(annotation);
                if(name == null) {
                    name = Character.toLowerCase(type.charAt(0)) + type.substring(1);
                }
                addModelAttribute(name, type, annotation.getLineNumber());
            }
        }
    }

    private static String annotationName(ModelAttributeAnnotationNode annotation) {
        for(ASTNode child : annotation.getChildren()) {
            if(child instanceof AnnotationElementNode element && (element.getElementName()
              .equals("name") || element.getElementName().equals("value"))) {
                return unquote(element.getElementValueText());
            }
        }
        String text = annotation.getArgumentText();
        return text != null && text.startsWith("\"") ? unquote(text) : null;
    }

    private void declareModelAttribute(AddModelAttributeStatementNode node) {
        List<ASTNode> children = node.getChildren();
        ASTNode value = children.get(children.size() - 1);
        addModelAttribute(node.getKeyText(), inferType(value), node.getLineNumber());
    }

    /** Model attributes belong to the whole method, even when added inside an if block. */
    private void addModelAttribute(String name, String type, int line) {
        Scope scope = table.getCurrentScope();
        while(scope.getKind() == ScopeKind.BLOCK) {
            scope = scope.getParent();
        }
        // Adding the same key twice is legal Spring code (the last value wins).
        if(scope.findLocal(name, SymbolKind.Namespace.MODEL).isEmpty()) {
            scope.put(new Symbol(name, SymbolKind.MODEL_ATTRIBUTE, type, line));
        }
    }

    private String inferType(ASTNode value) {
        if(value instanceof ObjectCreationExpressionNode creation) {
            return creation.getTypeName();
        }
        if(value instanceof IdentifierNode identifier) {
            return table.lookup(identifier.getName(), SymbolKind.LOCAL).map(Symbol::type).orElse(Symbol.UNKNOWN_TYPE);
        }
        if(value instanceof LiteralNode literal && literal.getValue().startsWith("\"")) {
            return "String";
        }
        return Symbol.UNKNOWN_TYPE;
    }

    private void inScope(String name, ScopeKind kind, ASTNode node, List<ASTNode> body) {
        table.enterScope(name, kind, node.getLineNumber());
        body.forEach(this::visit);
        table.exitScope();
    }

    private static String unquote(String text) {
        return text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"") ? text.substring(1, text.length() - 1) : text;
    }
}