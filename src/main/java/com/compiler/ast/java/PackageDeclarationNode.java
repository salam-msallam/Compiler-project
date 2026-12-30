package com.compiler.ast.java;

/** AST node for a {@code package ...;} declaration. */
public final class PackageDeclarationNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "PackageDeclarationNode";

    private final String packageName;

    public PackageDeclarationNode(String packageName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.packageName = packageName;
    }

    public String getPackageName() {
        throw new UnsupportedOperationException("TODO: implement getPackageName");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for PackageDeclarationNode");
    }
}
