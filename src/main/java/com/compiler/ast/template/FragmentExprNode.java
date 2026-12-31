package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import java.util.List;
import java.util.Locale;

/**
 * Template fragment. Supply a template, a selector, or both.
 * Only a selector may have children: zero or more positional arguments
 * in source order. Keep any quotes on the original template reference.
 */
public final class FragmentExprNode extends ASTNode {

    private static final String NODE_NAME = "FragmentExprNode";

    private final String templateName;
    private final String fragmentName;

    public FragmentExprNode(String templateName, String fragmentName, int lineNumber) {
        super(NODE_NAME, lineNumber);

        if (templateName == null && fragmentName == null) {
            throw new IllegalArgumentException(
                    "a template or fragment name is required");
        }
        if ((templateName != null && templateName.isBlank())
                || (fragmentName != null && fragmentName.isBlank())) {
            throw new IllegalArgumentException(
                    "provided names must not be blank");
        }

        this.templateName = templateName;
        this.fragmentName = fragmentName;
    }

    public String getTemplateName() {
        return templateName;
    }

    public String getFragmentName() {
        return fragmentName;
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
                "%s%s(template=%s, fragment=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                templateName,
                fragmentName,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
