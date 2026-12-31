package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import java.util.Locale;

/** AST leaf representing an HTML document type declaration. */
public final class DoctypeNode extends ASTNode {

    private static final String NODE_NAME = "DoctypeNode";

    private final String declaration;

    public DoctypeNode(String declaration, int lineNumber) {
        super(NODE_NAME, lineNumber);

        if (declaration == null || declaration.isBlank()) {
            throw new IllegalArgumentException(
                    "declaration must not be blank");
        }

        this.declaration = declaration;
    }

    public String getDeclaration() {
        return declaration;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException(
                    "indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(declaration=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                declaration,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}