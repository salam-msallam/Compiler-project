package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import java.util.Locale;

/**
 * Indexed access. Children are the target expression followed by the index expression.
 */
public final class IndexAccessNode extends ASTNode {

    private static final String NODE_NAME = "IndexAccessNode";

    public IndexAccessNode(int lineNumber) {
        super(NODE_NAME, lineNumber);
    }

    public ASTNode getTarget() {
        return getChildren().getFirst();
    }

    public ASTNode getIndex() {
        return getChildren().get(1);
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
