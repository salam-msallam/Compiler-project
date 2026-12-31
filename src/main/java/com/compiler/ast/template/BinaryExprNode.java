package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import java.util.Locale;

/**
 * Binary operation. Add the left operand, then the right operand.
 * The operator keeps its source spelling, including word forms such as "neq".
 */
public final class BinaryExprNode extends ASTNode {

    private static final String NODE_NAME = "BinaryExprNode";

    private final String operator;

    public BinaryExprNode(String operator, int lineNumber) {
        super(NODE_NAME, lineNumber);

        if (operator == null || operator.isBlank()) {
            throw new IllegalArgumentException(
                    "operator must not be blank");
        }

        this.operator = operator;
    }

    public String getOperator() {
        return operator;
    }

    public ASTNode getLeft() {
        return getChildren().getFirst();
    }

    public ASTNode getRight() {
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
                "%s%s(operator=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                operator,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
