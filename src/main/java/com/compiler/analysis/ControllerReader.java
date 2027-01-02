package com.compiler.analysis;

import com.compiler.ast.ASTNode;
import com.compiler.ast.java.AnnotationElementNode;
import com.compiler.ast.java.ClassDeclarationNode;
import com.compiler.ast.java.ControllerAnnotationNode;
import com.compiler.ast.java.FormalParameterNode;
import com.compiler.ast.java.GeneralAnnotationNode;
import com.compiler.ast.java.GetMappingAnnotationNode;
import com.compiler.ast.java.MethodDeclarationNode;
import com.compiler.ast.java.ModelAttributeAnnotationNode;
import com.compiler.ast.java.PostMappingAnnotationNode;
import com.compiler.ast.java.RequestMappingAnnotationNode;
import com.compiler.ast.java.ReturnStatementNode;
import com.compiler.ast.java.ReturnViewNode;
import com.compiler.ast.java.TypeDeclarationNode;
import com.compiler.symbols.Scope;
import com.compiler.symbols.Symbol;
import com.compiler.symbols.SymbolKind;

import java.util.ArrayList;
import java.util.List;

/** Reads the handler methods of one class: route, passed data and returned views. */
final class ControllerReader {

    private record Mapping(String httpMethod, String path) {
    }

    private final ProjectTypes types;

    ControllerReader(ProjectTypes types) {
        this.types = types;
    }

    /**
     * Returns no routes when the class is not a {@code @Controller}
     */
    List<ControllerRoute> read(
            TypeDeclarationNode declaration, ClassDeclarationNode type, String file, Scope classScope) {
        if (childrenOf(declaration, ControllerAnnotationNode.class).isEmpty()) {
            return List.of();
        }

        String basePath = "";
        for (RequestMappingAnnotationNode mapping
                : childrenOf(declaration, RequestMappingAnnotationNode.class)) {
            basePath = pathOf(mapping, mapping.getArgumentText());
        }

        List<MethodDeclarationNode> methods = childrenOf(type, MethodDeclarationNode.class);
        List<Symbol> shared = new ArrayList<>();
        for (MethodDeclarationNode method : methods) {
            for (ModelAttributeAnnotationNode annotation
                    : childrenOf(method, ModelAttributeAnnotationNode.class)) {
                shared.add(sharedAttribute(method, annotation));
            }
        }

        List<ControllerRoute> routes = new ArrayList<>();
        for (MethodDeclarationNode method : methods) {
            Mapping mapping = mappingOf(method);
            if (mapping == null || hasAnnotation(method, "ResponseBody")) {
                continue;
            }
            List<ViewReference> views = new ArrayList<>();
            collectViews(method, views);
            routes.add(new ControllerRoute(
                    type.getClassName(),
                    method.getMethodName(),
                    file,
                    method.getLineNumber(),
                    mapping.httpMethod(),
                    join(basePath, mapping.path()),
                    attributesOf(method, classScope, shared),
                    views));
        }
        return routes;
    }

    // ---------- route ----------

    private static Mapping mappingOf(MethodDeclarationNode method) {
        for (ASTNode child : method.getChildren()) {
            if (child instanceof GetMappingAnnotationNode get) {
                return new Mapping("GET", pathOf(get, get.getArgumentText()));
            }
            if (child instanceof PostMappingAnnotationNode post) {
                return new Mapping("POST", pathOf(post, post.getArgumentText()));
            }
            if (child instanceof RequestMappingAnnotationNode request) {
                String httpMethod = element(request, "method");
                return new Mapping(
                        httpMethod == null ? "ANY" : httpMethod.substring(httpMethod.lastIndexOf('.') + 1),
                        pathOf(request, request.getArgumentText()));
            }
            if (child instanceof GeneralAnnotationNode general) {
                switch (general.getAnnotationName()) {
                    case "PutMapping", "DeleteMapping", "PatchMapping" -> {
                        String name = general.getAnnotationName();
                        String httpMethod = name.substring(0, name.indexOf("Mapping")).toUpperCase();
                        return new Mapping(httpMethod, pathOf(general, general.getArgumentText()));
                    }
                    default -> {
                        // Not a mapping.
                    }
                }
            }
        }
        return null;
    }

    private static String pathOf(ASTNode annotation, String argumentText) {
        if (!childrenOf(annotation, AnnotationElementNode.class).isEmpty()) {
            String value = element(annotation, "value");
            String path = value != null ? value : element(annotation, "path");
            return path == null ? "" : unquote(path);
        }
        return argumentText == null ? "" : unquote(argumentText);
    }

    private static String join(String base, String path) {
        String joined = ("/" + base + "/" + path).replaceAll("/+", "/");
        return joined.length() > 1 && joined.endsWith("/")
                ? joined.substring(0, joined.length() - 1)
                : joined;
    }

    // ---------- passed data ----------

    private List<Symbol> attributesOf(
            MethodDeclarationNode method, Scope classScope, List<Symbol> shared) {
        List<Symbol> attributes = new ArrayList<>();
        methodScope(method, classScope).getSymbols().stream()
                .filter(s -> s.kind() == SymbolKind.MODEL_ATTRIBUTE)
                .forEach(attributes::add);

        // Spring also exposes a plain object parameter: "save(Product p)" passes "product".
        for (FormalParameterNode parameter : childrenOf(method, FormalParameterNode.class)) {
            if (parameter.getChildren().isEmpty() && types.isKnown(parameter.getTypeName())) {
                addIfAbsent(attributes, new Symbol(
                        defaultName(parameter.getTypeName()),
                        SymbolKind.MODEL_ATTRIBUTE,
                        parameter.getTypeName(),
                        parameter.getLineNumber()));
            }
        }
        shared.forEach(attribute -> addIfAbsent(attributes, attribute));
        return attributes;
    }

    /** {@code @ModelAttribute("x") T method()} passes "x" to every template of the class. */
    private static Symbol sharedAttribute(
            MethodDeclarationNode method, ModelAttributeAnnotationNode annotation) {
        String name = element(annotation, "name");
        if (name == null) {
            name = element(annotation, "value");
        }
        if (name == null && childrenOf(annotation, AnnotationElementNode.class).isEmpty()) {
            name = annotation.getArgumentText();
        }
        return new Symbol(
                name == null ? defaultName(method.getReturnTypeName()) : unquote(name),
                SymbolKind.MODEL_ATTRIBUTE,
                method.getReturnTypeName(),
                annotation.getLineNumber());
    }

    private static Scope methodScope(MethodDeclarationNode method, Scope classScope) {
        String prefix = method.getMethodName() + "(";
        return classScope.getChildren().stream()
                .filter(s -> s.getLine() == method.getLineNumber() && s.getName().startsWith(prefix))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "The symbol table was not built from this AST: no scope for "
                                + method.getMethodName()));
    }

    private static void addIfAbsent(List<Symbol> attributes, Symbol attribute) {
        if (attributes.stream().noneMatch(a -> a.name().equals(attribute.name()))) {
            attributes.add(attribute);
        }
    }

    /** Spring's default attribute name: Product gives product, List of Product gives productList. */
    private static String defaultName(String type) {
        String element = ProjectTypes.elementType(type);
        String name = element.equals(Symbol.UNKNOWN_TYPE) ? type : element + "List";
        return Character.toLowerCase(name.charAt(0)) + name.substring(1);
    }

    // ---------- views ----------

    private static void collectViews(ASTNode node, List<ViewReference> views) {
        if (node instanceof ReturnViewNode view) {
            views.add(viewOf(view.getViewName(), view.getLineNumber()));
        } else if (node instanceof ReturnStatementNode other) {
            String expression = other.getExpressionText();
            // e.g. return "redirect:/products/" + id;
            boolean redirect = expression.startsWith("\"redirect:") || expression.startsWith("\"forward:");
            views.add(new ViewReference(
                    expression,
                    other.getLineNumber(),
                    redirect ? ViewReference.Kind.REDIRECT : ViewReference.Kind.DYNAMIC));
        } else {
            node.getChildren().forEach(child -> collectViews(child, views));
        }
    }

    private static ViewReference viewOf(String text, int line) {
        if (text.startsWith("redirect:") || text.startsWith("forward:")) {
            return new ViewReference(text, line, ViewReference.Kind.REDIRECT);
        }
        // "products/list :: table" renders one fragment of products/list.
        int fragment = text.indexOf("::");
        String name = (fragment < 0 ? text : text.substring(0, fragment)).strip();
        return new ViewReference(
                name.startsWith("/") ? name.substring(1) : name, line, ViewReference.Kind.TEMPLATE);
    }

    // ---------- helpers ----------

    private static boolean hasAnnotation(ASTNode node, String name) {
        return childrenOf(node, GeneralAnnotationNode.class).stream()
                .anyMatch(a -> a.getAnnotationName().equals(name));
    }

    private static String element(ASTNode annotation, String name) {
        return childrenOf(annotation, AnnotationElementNode.class).stream()
                .filter(e -> e.getElementName().equals(name))
                .map(AnnotationElementNode::getElementValueText)
                .findFirst()
                .orElse(null);
    }

    private static <T extends ASTNode> List<T> childrenOf(ASTNode node, Class<T> type) {
        return node.getChildren().stream().filter(type::isInstance).map(type::cast).toList();
    }

    private static String unquote(String text) {
        return text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"")
                ? text.substring(1, text.length() - 1)
                : text;
    }
}
