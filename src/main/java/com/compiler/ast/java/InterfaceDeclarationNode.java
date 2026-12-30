package com.compiler.ast.java;

/** AST node for an interface declaration. */
public final class InterfaceDeclarationNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "InterfaceDeclarationNode";

    private final String interfaceName;

    public InterfaceDeclarationNode(String interfaceName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.interfaceName = interfaceName;
    }

    public String getInterfaceName() {
        throw new UnsupportedOperationException("TODO: implement getInterfaceName");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for InterfaceDeclarationNode");
    }
}
