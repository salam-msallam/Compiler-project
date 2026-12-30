package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST node for one variable declarator in a field or local variable declaration. */
public final class VariableDeclaratorNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "VariableDeclaratorNode";

    private final String variableName;

    public VariableDeclaratorNode(String variableName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.variableName = variableName;
    }

    public String getVariableName() {
        return variableName;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(variableName=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                variableName,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
