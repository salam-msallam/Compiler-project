package com.compiler.ast.java;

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
        throw new UnsupportedOperationException("TODO: implement getReceiverText");
    }

    public String getKeyText() {
        throw new UnsupportedOperationException("TODO: implement getKeyText");
    }

    public String getValueText() {
        throw new UnsupportedOperationException("TODO: implement getValueText");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for AddModelAttributeStatementNode");
    }
}
