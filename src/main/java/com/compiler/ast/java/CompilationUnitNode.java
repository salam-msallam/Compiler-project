package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST root for one parsed Java/Spring source file. */
public final class CompilationUnitNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "CompilationUnitNode";

    private final String sourceFile;

    public CompilationUnitNode(String sourceFile, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.sourceFile = sourceFile;
    }

    public String getSourceFile() {
        return sourceFile;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(sourceFile=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                sourceFile,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
