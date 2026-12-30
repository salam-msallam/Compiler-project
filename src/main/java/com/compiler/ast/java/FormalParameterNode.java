package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST node for one formal parameter in a method or constructor. */
public final class FormalParameterNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "FormalParameterNode";

    private final String typeName;
    private final String parameterName;

    public FormalParameterNode(String typeName, String parameterName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.typeName = typeName;
        this.parameterName = parameterName;
    }

    public String getTypeName() {
        return typeName;
    }

    public String getParameterName() {
        return parameterName;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(typeName=%s, parameterName=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                typeName,
                parameterName,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
