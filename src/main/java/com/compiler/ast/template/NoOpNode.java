package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import java.util.Locale;

/**
 * Thymeleaf no-operation token (_). This leaf has no children.
 */
public final class NoOpNode extends ASTNode {

    private static final String NODE_NAME = "NoOpNode";

    public NoOpNode(int lineNumber) {
        super(NODE_NAME, lineNumber);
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
