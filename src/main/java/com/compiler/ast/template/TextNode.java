package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import java.util.Locale;
import java.util.Objects;

/** AST leaf representing HTML text exactly as received from the lexer. */
public final class TextNode extends ASTNode {

    private static final String NODE_NAME = "TextNode";

    private final String text;

    public TextNode(String text, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.text = Objects.requireNonNull(text, "text must not be null");
    }

    public String getText() {
        return text;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException(
                    "indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(text=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                text,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
