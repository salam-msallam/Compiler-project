package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST node for a constructor declaration. */
public final class ConstructorDeclarationNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "ConstructorDeclarationNode";

    private final String constructorName;

    public ConstructorDeclarationNode(String constructorName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.constructorName = constructorName;
    }

    public String getConstructorName() {
        return constructorName;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(constructorName=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                constructorName,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
