package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import com.compiler.ast.IdentifierNode;
import java.util.Locale;

/**
 * Link placeholder such as {id}. Its only child is the required name identifier.
 */
public final class PathVariableNode extends ASTNode {

    private static final String NODE_NAME = "PathVariableNode";

    public PathVariableNode(int lineNumber) {
        super(NODE_NAME, lineNumber);
    }

    public IdentifierNode getName() {
        return (IdentifierNode) getChildren().getFirst();
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException(
                    "indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
