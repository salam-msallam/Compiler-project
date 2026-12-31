package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import java.util.List;
import java.util.Locale;

/**
 * Link with the original path, excluding the wrapper and parameter list.
 * Add zero or more VariableExprNode and PathVariableNode children in path
 * order, followed by zero or more AssignmentNode parameters in source order.
 */
public final class LinkExprNode extends ASTNode {

    private static final String NODE_NAME = "LinkExprNode";

    private final String path;

    public LinkExprNode(String path, int lineNumber) {
        super(NODE_NAME, lineNumber);

        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException(
                    "path must not be blank");
        }

        this.path = path;
    }

    public String getPath() {
        return path;
    }

    /** Returns only the dynamic parts. Static text is preserved in the path. */
    public List<ASTNode> getDynamicPathParts() {
        return getChildren().stream()
                .filter(child -> child instanceof VariableExprNode || child instanceof PathVariableNode)
                .toList();
    }

    public List<AssignmentNode> getParameters() {
        return getChildren().stream()
                .filter(AssignmentNode.class::isInstance)
                .map(AssignmentNode.class::cast)
                .toList();
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException(
                    "indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(path=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                path,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
