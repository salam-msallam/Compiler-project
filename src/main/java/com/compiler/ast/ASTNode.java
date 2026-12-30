package com.compiler.ast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Base type for every node in the project's abstract syntax tree.
 *
 * <p>Line {@code 0} is reserved for synthetic nodes, such as the project-wide
 * root. Nodes created from source code should use their real one-based line.
 */
public abstract class ASTNode {

    private final String nodeName;
    private final int lineNumber;
    private final List<ASTNode> children = new ArrayList<>();

    protected ASTNode(String nodeName, int lineNumber) {
        if (nodeName == null || nodeName.isBlank()) {
            throw new IllegalArgumentException("nodeName must not be blank");
        }
        if (lineNumber < 0) {
            throw new IllegalArgumentException("lineNumber must be zero or greater");
        }

        this.nodeName = nodeName;
        this.lineNumber = lineNumber;
    }

    public final String getNodeName() {
        return nodeName;
    }

    public final int getLineNumber() {
        return lineNumber;
    }

    public final void addChild(ASTNode child) {
        children.add(Objects.requireNonNull(child, "child must not be null"));
    }

    /** Returns a read-only view so only the node can mutate its child list. */
    public final List<ASTNode> getChildren() {
        return Collections.unmodifiableList(children);
    }

    /** Prints this node and its children using the requested indentation level. */
    public abstract void print(int indent);
}
