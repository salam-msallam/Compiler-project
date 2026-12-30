package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST node for a method declaration. */
public final class MethodDeclarationNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "MethodDeclarationNode";

    private final String methodName;
    private final String returnTypeName;

    public MethodDeclarationNode(String methodName, String returnTypeName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.methodName = methodName;
        this.returnTypeName = returnTypeName;
    }

    public String getMethodName() {
        return methodName;
    }

    public String getReturnTypeName() {
        return returnTypeName;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(methodName=%s, returnTypeName=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                methodName,
                returnTypeName,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
