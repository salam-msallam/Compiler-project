package com.compiler.analysis;

import com.compiler.ast.ASTNode;
import com.compiler.ast.IdentifierNode;
import com.compiler.ast.template.AssignmentNode;
import com.compiler.ast.template.AttributeNode;
import com.compiler.ast.template.EachNode;
import com.compiler.ast.template.ElementNode;
import com.compiler.ast.template.IndexAccessNode;
import com.compiler.ast.template.MemberAccessNode;
import com.compiler.ast.template.MethodCallNode;
import com.compiler.ast.template.PathVariableNode;
import com.compiler.ast.template.SelectionExprNode;
import com.compiler.ast.template.SpecialRefNode;
import com.compiler.ast.template.TemplateNode;
import com.compiler.ast.template.VariableExprNode;
import com.compiler.symbols.Symbol;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Checks the fields one template reads, using the types one controller method passes to it.
 * A type that is unknown, or that belongs to a library, is never reported.
 */
final class TemplateFieldChecker {

    /** Objects Thymeleaf provides by itself. */
    private static final Set<String> BUILT_IN_VARIABLES = Set.of("param", "session", "application");

    /**
     * Names visible at one element.
     *
     * @param object type selected by th:object, or null outside any th:object
     */
    private record Context(Map<String, String> variables, String object) {

        Context with(String name, String type) {
            Map<String, String> extended = new HashMap<>(variables);
            extended.put(name, type);
            return new Context(extended, object);
        }

        Context select(String type) {
            return new Context(variables, type);
        }
    }

    private final ProjectTypes types;
    private final ControllerRoute route;
    private final String file;
    private final Consumer<RelationProblem> problems;

    TemplateFieldChecker(
            ProjectTypes types,
            ControllerRoute route,
            TemplateUsage template,
            Consumer<RelationProblem> problems) {
        this.types = types;
        this.route = route;
        this.file = template.fileName();
        this.problems = problems;
    }

    void check(TemplateNode template) {
        Map<String, String> variables = new HashMap<>();
        route.attributes().forEach(a -> variables.put(a.name(), a.type()));
        visitChildren(template, new Context(variables, null));
    }

    private void visitChildren(ASTNode node, Context context) {
        for (ASTNode child : node.getChildren()) {
            if (child instanceof ElementNode element) {
                visitElement(element, context);
            }
        }
    }

    /** Thymeleaf runs th:each first, then th:object, then th:with, whatever their written order. */
    private void visitElement(ElementNode element, Context outer) {
        Context context = outer;
        for (ASTNode value : valuesOf(element, "th:each")) {
            EachNode each = (EachNode) value;
            String collection = typeOf(each.getCollection(), context, false);
            String item = each.getIterationVariable().getName();
            String status = each.getStatusVariable() == null
                    ? item + "Stat"
                    : each.getStatusVariable().getName();
            context = context
                    .with(item, ProjectTypes.elementType(collection))
                    .with(status, Symbol.UNKNOWN_TYPE);
        }
        for (ASTNode value : valuesOf(element, "th:object")) {
            context = context.select(typeOf(value, context, false));
        }
        for (ASTNode value : valuesOf(element, "th:with")) {
            AssignmentNode local = (AssignmentNode) value;
            context = context.with(
                    local.getName().getName(), typeOf(local.getValue(), context, false));
        }

        for (ASTNode child : element.getChildren()) {
            if (child instanceof AttributeNode attribute && !isScoping(attribute)) {
                for (ASTNode value : attribute.getChildren()) {
                    typeOf(value, context, false);
                }
            }
        }
        visitChildren(element, context);
    }

    /**
     * Returns an expression's type, reporting unknown fields on the way.
     *
     * @param selection true inside <code>*{...}</code>
     */
    private String typeOf(ASTNode node, Context context, boolean selection) {
        if (node instanceof VariableExprNode variable) {
            return typeOf(variable.getExpression(), context, false);
        }
        if (node instanceof SelectionExprNode selected) {
            return typeOf(selected.getExpression(), context, true);
        }
        if (node instanceof IdentifierNode identifier) {
            return selection
                    ? selectedType(identifier, context)
                    : context.variables().getOrDefault(identifier.getName(), Symbol.UNKNOWN_TYPE);
        }
        if (node instanceof MemberAccessNode access) {
            return fieldType(typeOf(access.getTarget(), context, selection), access.getProperty());
        }
        if (node instanceof MethodCallNode call) {
            String target = typeOf(call.getTarget(), context, selection);
            call.getArguments().forEach(a -> typeOf(a, context, selection));
            return types.returnType(target, call.getMethodName().getName())
                    .orElse(Symbol.UNKNOWN_TYPE);
        }
        if (node instanceof IndexAccessNode access) {
            typeOf(access.getIndex(), context, selection);
            return ProjectTypes.elementType(typeOf(access.getTarget(), context, selection));
        }
        if (node instanceof AssignmentNode assignment) {
            return typeOf(assignment.getValue(), context, selection);
        }
        if (!(node instanceof SpecialRefNode || node instanceof PathVariableNode)) {
            node.getChildren().forEach(child -> typeOf(child, context, selection));
        }
        return Symbol.UNKNOWN_TYPE;
    }

    private String selectedType(IdentifierNode identifier, Context context) {
        if (context.object() != null) {
            return fieldType(context.object(), identifier);
        }
        // Without th:object, *{x} means the same as ${x}.
        String name = identifier.getName();
        if (!context.variables().containsKey(name) && !BUILT_IN_VARIABLES.contains(name)) {
            problems.accept(new RelationProblem(
                    RelationProblem.Kind.MISSING_VARIABLE,
                    file,
                    identifier.getLineNumber(),
                    "*{" + name + "} is outside any th:object and "
                            + route.displayName() + " does not pass '" + name + "'"));
        }
        return context.variables().getOrDefault(name, Symbol.UNKNOWN_TYPE);
    }

    private String fieldType(String type, IdentifierNode field) {
        if (!types.isKnown(type)) {
            return Symbol.UNKNOWN_TYPE;
        }
        return types.propertyType(type, field.getName()).orElseGet(() -> {
            problems.accept(new RelationProblem(
                    RelationProblem.Kind.UNKNOWN_FIELD,
                    file,
                    field.getLineNumber(),
                    "class " + type + " has no field '" + field.getName() + "'"));
            return Symbol.UNKNOWN_TYPE;
        });
    }

    private static boolean isScoping(AttributeNode attribute) {
        return Set.of("th:each", "th:object", "th:with").contains(attribute.getName().toLowerCase());
    }

    private static List<ASTNode> valuesOf(ElementNode element, String attributeName) {
        List<ASTNode> values = new ArrayList<>();
        for (ASTNode child : element.getChildren()) {
            if (child instanceof AttributeNode attribute
                    && attribute.getName().equalsIgnoreCase(attributeName)) {
                values.addAll(attribute.getChildren());
            }
        }
        return values;
    }
}
