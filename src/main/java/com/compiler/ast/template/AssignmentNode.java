package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import com.compiler.ast.IdentifierNode;
import java.util.Locale;

/**
 * Assignment or link parameter. Both children are required:
 * the name identifier followed by the value expression.
 */
public final class AssignmentNode extends ASTNode {

    private static final String NODE_NAME = "AssignmentNode";

    public AssignmentNode(int lineNumber) {
        super(NODE_NAME, lineNumber);
    }

    public IdentifierNode getName() {
        return (IdentifierNode) getChildren().getFirst();
    }

    public ASTNode getValue() {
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
