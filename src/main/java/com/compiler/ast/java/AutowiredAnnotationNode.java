package com.compiler.ast.java;

/** AST node for the {@code @Autowired} annotation. */
public final class AutowiredAnnotationNode extends SpringAnnotationNode {

    private static final String NODE_NAME = "AutowiredAnnotationNode";

    public AutowiredAnnotationNode(int lineNumber) {
        super(NODE_NAME, lineNumber);
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for AutowiredAnnotationNode");
    }
}
