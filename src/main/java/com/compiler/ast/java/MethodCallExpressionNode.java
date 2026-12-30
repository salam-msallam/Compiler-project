package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST node for a method call expression. */
public final class MethodCallExpressionNode extends JavaExpressionNode {

    private static final String NODE_NAME = "MethodCallExpressionNode";

    private final String calleeText;
    private final String argumentText;

    public MethodCallExpressionNode(String calleeText, String argumentText, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.calleeText = calleeText;
        this.argumentText = argumentText;
    }

    public String getCalleeText() {
        return calleeText;
    }

    public String getArgumentText() {
        return argumentText;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(calleeText=%s, argumentText=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                calleeText,
                argumentText,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
