package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST node for a class declaration. */
public final class ClassDeclarationNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "ClassDeclarationNode";

    private final String className;

    public ClassDeclarationNode(String className, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.className = className;
    }

    public String getClassName() {
        return className;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(className=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                className,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
