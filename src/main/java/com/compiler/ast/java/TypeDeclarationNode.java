package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.List;
import java.util.Locale;

/** AST node grouping annotations/modifiers with a class or interface declaration. */
public final class TypeDeclarationNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "TypeDeclarationNode";

    private final List<String> modifiers;

    public TypeDeclarationNode(List<String> modifiers, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.modifiers = modifiers;
    }

    public List<String> getModifiers() {
        return modifiers;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(modifiers=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                modifiers,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
