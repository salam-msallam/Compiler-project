package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import java.util.Locale;

/**
 * For "? :" add the condition, then the true and false expressions.
 * For "?" omit the false expression. For "?:" add the value and fallback only.
 */
public final class ConditionalExprNode extends ASTNode {

    private static final String NODE_NAME = "ConditionalExprNode";

    private final String operator;

    public ConditionalExprNode(String operator, int lineNumber) {
        super(NODE_NAME, lineNumber);

        if (!"? :".equals(operator) && !"?".equals(operator) && !"?:".equals(operator)) {
            throw new IllegalArgumentException(
                    "operator must be ? :, ? or ?:");
        }

        this.operator = operator;
    }

    public String getOperator() {
        return operator;
    }

    /** Returns the condition, or the value being tested for Elvis. */
    public ASTNode getConditionOrValue() {
        return getChildren().getFirst();
    }

    /** Elvis uses its first child as the result and has no separate then branch. */
    public ASTNode getThenExpression() {
        return operator.equals("?:") ? null : getChildren().get(1);
    }

    /** Returns the false branch or Elvis fallback, or null for if-then. */
    public ASTNode getFallback() {
        return operator.equals("?") ? null : getChildren().getLast();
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
