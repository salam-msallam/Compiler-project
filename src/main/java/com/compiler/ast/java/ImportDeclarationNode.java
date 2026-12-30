package com.compiler.ast.java;

/** AST node for an {@code import ...;} declaration. */
public final class ImportDeclarationNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "ImportDeclarationNode";

    private final String importedName;
    private final boolean isStatic;
    private final boolean isWildcard;

    public ImportDeclarationNode(
            String importedName,
            boolean isStatic,
            boolean isWildcard,
            int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.importedName = importedName;
        this.isStatic = isStatic;
        this.isWildcard = isWildcard;
    }

    public String getImportedName() {
        throw new UnsupportedOperationException("TODO: implement getImportedName");
    }

    public boolean isStatic() {
        throw new UnsupportedOperationException("TODO: implement isStatic");
    }

    public boolean isWildcard() {
        throw new UnsupportedOperationException("TODO: implement isWildcard");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for ImportDeclarationNode");
    }
}
