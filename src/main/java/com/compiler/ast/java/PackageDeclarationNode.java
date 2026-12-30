package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST node for a {@code package ...;} declaration. */
public final class PackageDeclarationNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "PackageDeclarationNode";

    private final String packageName;

    public PackageDeclarationNode(String packageName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.packageName = packageName;
    }

    public String getPackageName() {
        return packageName;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(packageName=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                packageName,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
