package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST node for {@code model.addAttribute("key", value);}. */
public final class AddModelAttributeStatementNode extends JavaStatementNode {

    private static final String NODE_NAME = "AddModelAttributeStatementNode";

    private final String receiverText;
    private final String keyText;
    private final String valueText;

    public AddModelAttributeStatementNode(
            String receiverText,
            String keyText,
            String valueText,
            int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.receiverText = receiverText;
        this.keyText = keyText;
        this.valueText = valueText;
    }

    public String getReceiverText() {
        return receiverText;
    }

    public String getKeyText() {
        return keyText;
    }

    public String getValueText() {
        return valueText;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(receiverText=%s, keyText=%s, valueText=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                receiverText,
                keyText,
                valueText,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
