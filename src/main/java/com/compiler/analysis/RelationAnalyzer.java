package com.compiler.analysis;

import com.compiler.ast.ASTNode;
import com.compiler.ast.IdentifierNode;
import com.compiler.ast.ProgramNode;
import com.compiler.ast.java.ClassDeclarationNode;
import com.compiler.ast.java.CompilationUnitNode;
import com.compiler.ast.java.InterfaceDeclarationNode;
import com.compiler.ast.java.TypeDeclarationNode;
import com.compiler.ast.template.AttributeNode;
import com.compiler.ast.template.MemberAccessNode;
import com.compiler.ast.template.SelectionExprNode;
import com.compiler.ast.template.TemplateNode;
import com.compiler.symbols.Scope;
import com.compiler.symbols.ScopeKind;
import com.compiler.symbols.Symbol;
import com.compiler.symbols.SymbolKind;
import com.compiler.symbols.SymbolTable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Links Spring controllers to the Thymeleaf templates they return and checks that
 * the templates exist, get the variables they use and read fields that exist.
 *
 * <p>The symbol table must be built from the same AST, and must name each template by
 * its path under templates/ (e.g. {@code products/list}), because that is the name a
 * controller returns.
 */
public final class RelationAnalyzer {

    public RelationReport analyze(ProgramNode program, SymbolTable table) {
        ProjectTypes types = new ProjectTypes(table);
        List<ControllerRoute> routes = new ArrayList<>();
        Map<TemplateUsage, TemplateNode> templates = new LinkedHashMap<>();
        read(program, table, types, routes, templates);

        // A set, because several methods may return the same faulty template.
        Set<RelationProblem> problems = new LinkedHashSet<>();
        for (ControllerRoute route : routes) {
            check(route, types, templates, problems);
        }
        return new RelationReport(routes, List.copyOf(templates.keySet()), List.copyOf(problems));
    }

    /** The builder opens one global child scope per class and template, in AST order. */
    private static void read(
            ProgramNode program,
            SymbolTable table,
            ProjectTypes types,
            List<ControllerRoute> routes,
            Map<TemplateUsage, TemplateNode> templates) {
        ControllerReader controllers = new ControllerReader(types);
        Iterator<Scope> scopes = table.getGlobalScope().getChildren().iterator();

        for (ASTNode file : program.getChildren()) {
            if (file instanceof TemplateNode template) {
                Scope scope = next(scopes, ScopeKind.TEMPLATE);
                templates.put(usageOf(template, scope), template);
            } else if (file instanceof CompilationUnitNode unit) {
                for (ASTNode child : unit.getChildren()) {
                    if (child instanceof TypeDeclarationNode declaration) {
                        for (ASTNode type : declaration.getChildren()) {
                            if (type instanceof ClassDeclarationNode c) {
                                Scope scope = next(scopes, ScopeKind.CLASS);
                                String source = unit.getSourceFile() == null
                                        ? c.getClassName() + ".java"
                                        : unit.getSourceFile();
                                routes.addAll(controllers.read(declaration, c, source, scope));
                            } else if (type instanceof InterfaceDeclarationNode) {
                                next(scopes, ScopeKind.CLASS);
                            }
                        }
                    }
                }
            }
        }
    }

    private static Scope next(Iterator<Scope> scopes, ScopeKind expected) {
        if (scopes.hasNext()) {
            Scope scope = scopes.next();
            if (scope.getKind() == expected) {
                return scope;
            }
        }
        throw new IllegalArgumentException("The symbol table was not built from this AST");
    }

    // ---------- template usage ----------

    private static TemplateUsage usageOf(TemplateNode template, Scope scope) {
        List<Symbol> variables = scope.getSymbols().stream()
                .filter(s -> s.kind() == SymbolKind.TEMPLATE_VARIABLE)
                .toList();
        List<Symbol> loopVariables = new ArrayList<>();
        collectLoopVariables(scope, loopVariables);
        Set<String> formObjects = new LinkedHashSet<>();
        Set<String> fields = new LinkedHashSet<>();
        collectSelections(template, formObjects, fields);
        return new TemplateUsage(
                scope.getName(),
                variables,
                loopVariables,
                List.copyOf(formObjects),
                List.copyOf(fields));
    }

    private static void collectLoopVariables(Scope scope, List<Symbol> into) {
        for (Scope child : scope.getChildren()) {
            child.getSymbols().stream()
                    .filter(s -> s.kind() == SymbolKind.LOOP_VARIABLE)
                    .forEach(into::add);
            collectLoopVariables(child, into);
        }
    }

    private static void collectSelections(ASTNode node, Set<String> objects, Set<String> fields) {
        if (node instanceof AttributeNode attribute
                && attribute.getName().equalsIgnoreCase("th:object")
                && attribute.getValue() != null) {
            objects.add(attribute.getValue().replaceAll("^[\"']|[\"']$", ""));
        }
        if (node instanceof SelectionExprNode selection) {
            ASTNode root = selection.getExpression();
            while (root instanceof MemberAccessNode access) {
                root = access.getTarget();
            }
            if (root instanceof IdentifierNode identifier) {
                fields.add(identifier.getName());
            }
        }
        node.getChildren().forEach(child -> collectSelections(child, objects, fields));
    }

    // ---------- checks ----------

    private static void check(
            ControllerRoute route,
            ProjectTypes types,
            Map<TemplateUsage, TemplateNode> templates,
            Set<RelationProblem> problems) {
        if (route.views().isEmpty()) {
            problems.add(new RelationProblem(
                    RelationProblem.Kind.UNRESOLVED_VIEW,
                    route.file(),
                    route.line(),
                    route.displayName() + " does not return a view name, so its template was not checked"));
        }
        for (ViewReference view : route.views()) {
            switch (view.kind()) {
                case REDIRECT -> {
                    // No template is rendered.
                }
                case DYNAMIC -> problems.add(new RelationProblem(
                        RelationProblem.Kind.UNRESOLVED_VIEW,
                        route.file(),
                        view.line(),
                        route.displayName() + " returns '" + view.name()
                                + "', which is not a literal template name, so it was not checked"));
                case TEMPLATE -> checkTemplate(route, view, types, templates, problems);
            }
        }
    }

    private static void checkTemplate(
            ControllerRoute route,
            ViewReference view,
            ProjectTypes types,
            Map<TemplateUsage, TemplateNode> templates,
            Set<RelationProblem> problems) {
        TemplateUsage template = templates.keySet().stream()
                .filter(t -> t.name().equals(view.name()))
                .findFirst()
                .orElse(null);
        if (template == null) {
            problems.add(new RelationProblem(
                    RelationProblem.Kind.MISSING_TEMPLATE,
                    route.file(),
                    view.line(),
                    route.displayName() + " returns '" + view.name()
                            + "', but there is no such template"));
            return;
        }

        for (Symbol variable : template.variables()) {
            if (!route.passes(variable.name())) {
                problems.add(new RelationProblem(
                        RelationProblem.Kind.MISSING_VARIABLE,
                        template.fileName(),
                        variable.line(),
                        "${" + variable.name() + "} is not passed by " + route.displayName()));
            }
        }
        new TemplateFieldChecker(types, route, template, problems::add).check(templates.get(template));
    }
}
