package com.compiler.ast.css;

import com.compiler.ast.ASTNode;
import java.util.List;
import java.util.Locale;

/**
 * Add one or more CssSelectorNode children followed by zero or more
 * CssDeclarationNode children, preserving source order within each group.
 */
public final class CssRuleNode extends ASTNode {

    private static final String NODE_NAME = "CssRuleNode";

    public CssRuleNode(int lineNumber) {
        super(NODE_NAME, lineNumber);
        if (lineNumber < 1) {
            throw new IllegalArgumentException("lineNumber must be at least one");
        }
    }

    public List<CssSelectorNode> getSelectors() {
        return getChildren().stream()
                .filter(CssSelectorNode.class::isInstance)
                .map(CssSelectorNode.class::cast)
                .toList();
    }

    public List<CssDeclarationNode> getDeclarations() {
        return getChildren().stream()
                .filter(CssDeclarationNode.class::isInstance)
                .map(CssDeclarationNode.class::cast)
                .toList();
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
