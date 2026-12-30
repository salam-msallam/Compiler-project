package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST node for an interface declaration. */
public final class InterfaceDeclarationNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "InterfaceDeclarationNode";

    private final String interfaceName;

    public InterfaceDeclarationNode(String interfaceName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.interfaceName = interfaceName;
    }

    public String getInterfaceName() {
        return interfaceName;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(interfaceName=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                interfaceName,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
