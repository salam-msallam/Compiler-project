package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import com.compiler.ast.IdentifierNode;
import java.util.Locale;

/**
 * Property access. Children are the target expression followed by the property identifier.
 */
public final class MemberAccessNode extends ASTNode {

    private static final String NODE_NAME = "MemberAccessNode";

    private final boolean safe;

    public MemberAccessNode(boolean safe, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.safe = safe;
    }

    public boolean isSafe() {
        return safe;
    }

    public ASTNode getTarget() {
        return getChildren().getFirst();
    }

    public IdentifierNode getProperty() {
        return (IdentifierNode) getChildren().get(1);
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
