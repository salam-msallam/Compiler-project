package com.compiler.ast.java;

/** AST root for one parsed Java/Spring source file. */
public final class CompilationUnitNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "CompilationUnitNode";

    private final String sourceFile;

    public CompilationUnitNode(String sourceFile, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.sourceFile = sourceFile;
    }

    public String getSourceFile() {
        throw new UnsupportedOperationException("TODO: implement getSourceFile");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for CompilationUnitNode");
    }
}
