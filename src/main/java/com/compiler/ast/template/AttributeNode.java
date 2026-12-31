package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import java.util.Locale;

/** AST node representing an HTML attribute with an optional source value. */
public final class AttributeNode extends ASTNode {

    private static final String NODE_NAME = "AttributeNode";

    private final String name;
    private final String value;

    public AttributeNode(String name, String value, int lineNumber) {
        super(NODE_NAME, lineNumber);

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "name must not be blank");
        }

        this.name = name;
        this.value = value;
    }

    public String getName() {
        return name;
    }

    /** Returns the original value including quotes, or null if omitted. */
    public String getValue() {
        return value;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException(
                    "indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(name=%s%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                name,
                value == null ? "" : ", value=" + value,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
