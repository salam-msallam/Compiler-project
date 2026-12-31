package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import java.util.Locale;
import java.util.Objects;

/** AST node representing an HTML element. */
public final class ElementNode extends ASTNode {

    private static final String NODE_NAME = "ElementNode";

    private final String tagName;
    private final ElementType elementType;

    public ElementNode(String tagName,
                       ElementType elementType,
                       int lineNumber) {

        super(NODE_NAME, lineNumber);

        if (tagName == null || tagName.isBlank()) {
            throw new IllegalArgumentException(
                    "tagName must not be blank");
        }

        this.tagName = tagName;

        this.elementType = Objects.requireNonNull(
                elementType, "elementType must not be null");
    }

    public String getTagName() {
        return tagName;
    }

    public ElementType getElementType() {
        return elementType;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException(
                    "indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(tagName=%s, type=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                tagName,
                elementType,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}