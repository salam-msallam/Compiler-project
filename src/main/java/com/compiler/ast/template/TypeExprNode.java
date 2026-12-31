package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import java.util.List;
import java.util.Locale;

/**
 * Static type reference or object creation with the original type name.
 * Static references have no children. For creation, add zero or more
 * constructor argument expressions in source order.
 */
public final class TypeExprNode extends ASTNode {

    private static final String NODE_NAME = "TypeExprNode";

    private final String typeName;
    private final boolean creation;

    public TypeExprNode(String typeName, boolean creation, int lineNumber) {
        super(NODE_NAME, lineNumber);

        if (typeName == null || typeName.isBlank()) {
            throw new IllegalArgumentException(
                    "typeName must not be blank");
        }

        this.typeName = typeName;
        this.creation = creation;
    }

    public String getTypeName() {
        return typeName;
    }

    public boolean isCreation() {
        return creation;
    }

    public List<ASTNode> getArguments() {
        return getChildren();
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException(
                    "indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(type=%s, creation=%b, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                typeName,
                creation,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
