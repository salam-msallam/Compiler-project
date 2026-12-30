package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST node for a field/member access expression such as {@code product.name}. */
public final class FieldAccessExpressionNode extends JavaExpressionNode {

    private static final String NODE_NAME = "FieldAccessExpressionNode";

    private final String memberName;

    public FieldAccessExpressionNode(String memberName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.memberName = memberName;
    }

    public String getMemberName() {
        return memberName;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(memberName=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                memberName,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
