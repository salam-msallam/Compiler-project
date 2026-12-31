package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import com.compiler.ast.IdentifierNode;
import java.util.Locale;

/**
 * Utility object (#) or bean reference (@).
 * Its only required child is the IdentifierNode after the prefix.
 */
public final class SpecialRefNode extends ASTNode {

    private static final String NODE_NAME = "SpecialRefNode";

    private final String prefix;

    public SpecialRefNode(String prefix, int lineNumber) {
        super(NODE_NAME, lineNumber);

        if (!"#".equals(prefix) && !"@".equals(prefix)) {
            throw new IllegalArgumentException(
                    "prefix must be # or @");
        }

        this.prefix = prefix;
    }

    public String getPrefix() {
        return prefix;
    }

    public IdentifierNode getName() {
        return (IdentifierNode) getChildren().getFirst();
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException(
                    "indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(prefix=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                prefix,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
