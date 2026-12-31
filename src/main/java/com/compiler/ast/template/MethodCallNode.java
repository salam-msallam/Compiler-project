package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import com.compiler.ast.IdentifierNode;
import java.util.List;
import java.util.Locale;

/**
 * Method invocation. Add the target expression, the method identifier,
 * then zero or more argument expressions in source order.
 */
public final class MethodCallNode extends ASTNode {

    private static final String NODE_NAME = "MethodCallNode";

    private final boolean safe;

    public MethodCallNode(boolean safe, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.safe = safe;
    }

    public boolean isSafe() {
        return safe;
    }

    public ASTNode getTarget() {
        return getChildren().getFirst();
    }

    public IdentifierNode getMethodName() {
        return (IdentifierNode) getChildren().get(1);
    }

    /** Returns a read-only view of the arguments after the call has been built. */
    public List<ASTNode> getArguments() {
        List<ASTNode> children = getChildren();
        return children.subList(2, children.size());
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException(
                    "indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(safe=%b, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                safe,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
