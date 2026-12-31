package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import java.util.Locale;

/**
 * Unary operation (-, ! or not). Its only child is the required operand.
 */
public final class UnaryExprNode extends ASTNode {

    private static final String NODE_NAME = "UnaryExprNode";

    private final String operator;

    public UnaryExprNode(String operator, int lineNumber) {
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

    public ASTNode getOperand() {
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
