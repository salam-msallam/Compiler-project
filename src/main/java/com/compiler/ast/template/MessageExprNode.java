package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import java.util.List;
import java.util.Locale;

/**
 * Message lookup with a required, possibly dotted key.
 * Children are zero or more argument expressions in source order.
 */
public final class MessageExprNode extends ASTNode {

    private static final String NODE_NAME = "MessageExprNode";

    private final String key;

    public MessageExprNode(String key, int lineNumber) {
        super(NODE_NAME, lineNumber);

        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException(
                    "key must not be blank");
        }

        this.key = key;
    }

    public String getKey() {
        return key;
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
                "%s%s(key=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                key,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
