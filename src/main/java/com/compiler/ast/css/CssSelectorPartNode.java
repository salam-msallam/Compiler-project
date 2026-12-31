package com.compiler.ast.css;

import com.compiler.ast.ASTNode;
import com.compiler.ast.IdentifierNode;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * One selector component or combinator. TYPE, CLASS and ID take one IdentifierNode.
 * ATTRIBUTE takes its name (IdentifierNode), then a LiteralNode or IdentifierNode
 * value if an operator is present. Pseudo selectors take their name (IdentifierNode)
 * followed by optional CssSelectorNode or CssValueNode arguments in source order.
 * UNIVERSAL and all combinators have no children.
 */
public final class CssSelectorPartNode extends ASTNode {

    private static final String NODE_NAME = "CssSelectorPartNode";

    public enum Kind {
        TYPE, UNIVERSAL, CLASS, ID, ATTRIBUTE, PSEUDO_CLASS, PSEUDO_ELEMENT,
        DESCENDANT, CHILD, ADJACENT_SIBLING, GENERAL_SIBLING
    }

    private final Kind kind;
    private final String text;
    private final String operator;

    public CssSelectorPartNode(Kind kind, String text, int lineNumber) {
        this(kind, text, null, lineNumber);
    }

    public CssSelectorPartNode(Kind kind, String text, String operator, int lineNumber) {
        super(NODE_NAME, lineNumber);
        if (lineNumber < 1) {
            throw new IllegalArgumentException("lineNumber must be at least one");
        }
        this.kind = Objects.requireNonNull(kind, "kind must not be null");
        if (text == null || text.isEmpty() || (kind != Kind.DESCENDANT && text.isBlank())) {
            throw new IllegalArgumentException("Only a descendant may contain just whitespace");
        }
        if (operator != null) {
            if (kind != Kind.ATTRIBUTE) {
                throw new IllegalArgumentException("Only attribute selectors have an operator");
            }
            switch (operator) {
                case "=", "~=", "|=", "^=", "$=", "*=" -> { }
                default -> throw new IllegalArgumentException("Unsupported attribute operator: " + operator);
            }
        }
        this.text = text;
        this.operator = operator;
    }

    public Kind getKind() {
        return kind;
    }

    public String getText() {
        return text;
    }

    public String getOperator() {
        return operator;
    }

    /** After construction, returns the name or null for a universal selector or combinator. */
    public IdentifierNode getName() {
        return switch (kind) {
            case TYPE, CLASS, ID, ATTRIBUTE, PSEUDO_CLASS, PSEUDO_ELEMENT ->
                    (IdentifierNode) getChildren().getFirst();
            default -> null;
        };
    }

    /**
     * Once built, returns the children following the optional name:
     * an attribute value, pseudo-selector arguments, or an empty list.
     */
    public List<ASTNode> getArguments() {
        List<ASTNode> children = getChildren();
        return getName() == null ? List.of() : children.subList(1, children.size());
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException(
                    "indent must be zero or greater");
        }

        String display = text.replace("\r", "\\r").replace("\n", "\\n").replace("\t", "\\t");
        System.out.printf(
                Locale.ROOT,
                "%s%s(kind=%s, text=%s%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                kind,
                display,
                operator == null ? "" : ", operator='" + operator + "'",
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
