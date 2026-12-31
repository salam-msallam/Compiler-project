package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import java.util.List;
import java.util.Locale;

/**
 * Literal substitution with zero or more children in source order.
 * Use LiteralNode for exact text spans (including spaces) interleaved
 * with variable, selection, message or link expressions.
 */
public final class LiteralSubstNode extends ASTNode {

    private static final String NODE_NAME = "LiteralSubstNode";

    public LiteralSubstNode(int lineNumber) {
        super(NODE_NAME, lineNumber);
    }

    public List<ASTNode> getParts() {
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
                "%s%s(line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
