package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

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
        return importedName;
    }

    public boolean isStatic() {
        return isStatic;
    }

    public boolean isWildcard() {
        return isWildcard;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(importedName=%s, isStatic=%s, isWildcard=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                importedName,
                isStatic,
                isWildcard,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
