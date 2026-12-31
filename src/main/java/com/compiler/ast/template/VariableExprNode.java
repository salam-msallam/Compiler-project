package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import java.util.Locale;

/**
 * Thymeleaf variable expression. Its only child is the expression inside ${...}.
 */
public final class VariableExprNode extends ASTNode {

    private static final String NODE_NAME = "VariableExprNode";

    public VariableExprNode(int lineNumber) {
        super(NODE_NAME, lineNumber);
    }

    public ASTNode getExpression() {
        return getChildren().getFirst();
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
