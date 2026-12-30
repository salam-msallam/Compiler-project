package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST node for a field declaration. */
public final class FieldDeclarationNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "FieldDeclarationNode";

    private final String typeName;

    public FieldDeclarationNode(String typeName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.typeName = typeName;
    }

    public String getTypeName() {
        return typeName;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(typeName=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                typeName,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
