package com.compiler.printer;

import com.compiler.ast.ASTNode;

import java.util.Objects;

/** Provides the common entry point for printing a complete AST. */
public final class ASTPrinter {

    /** Prints the complete tree starting at indentation level zero. */
    public void print(ASTNode root) {
        print(root, 0);
    }

    /** Prints the complete tree starting at the requested indentation level. */
    public void print(ASTNode root, int initialIndent) {
        Objects.requireNonNull(root, "root must not be null");

        if (initialIndent < 0) {
            throw new IllegalArgumentException("initialIndent must be zero or greater");
        }

        root.print(initialIndent);
    }
}
