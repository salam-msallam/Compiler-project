package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import com.compiler.ast.IdentifierNode;
import java.util.Locale;

/**
 * Thymeleaf iteration. Add the iteration identifier, the optional status
 * identifier, then the collection expression before reading the roles.
 */
public final class EachNode extends ASTNode {

    private static final String NODE_NAME = "EachNode";

    public EachNode(int lineNumber) {
        super(NODE_NAME, lineNumber);
    }

    public IdentifierNode getIterationVariable() {
        return (IdentifierNode) getChildren().getFirst();
    }

    /** Returns null when the iteration has no status variable. */
    public IdentifierNode getStatusVariable() {
        return getChildren().size() == 3 ? (IdentifierNode) getChildren().get(1) : null;
    }

    public ASTNode getCollection() {
        return getChildren().getLast();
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
