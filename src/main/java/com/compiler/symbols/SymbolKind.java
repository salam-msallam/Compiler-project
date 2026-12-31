package com.compiler.symbols;

/** Kind of a symbol. Kinds in the same namespace cannot share a name in one scope. */
public enum SymbolKind {
    CLASS(Namespace.TYPE),
    INTERFACE(Namespace.TYPE),
    FIELD(Namespace.VARIABLE),
    PARAMETER(Namespace.VARIABLE),
    LOCAL(Namespace.VARIABLE),
    LOOP_VARIABLE(Namespace.VARIABLE),
    TEMPLATE_LOCAL(Namespace.VARIABLE),
    CONSTRUCTOR(Namespace.CONSTRUCTOR),
    METHOD(Namespace.METHOD),
    MODEL_ATTRIBUTE(Namespace.MODEL),
    TEMPLATE(Namespace.TEMPLATE),
    TEMPLATE_VARIABLE(Namespace.TEMPLATE_VARIABLE),
    CSS_CLASS(Namespace.CSS_CLASS),
    CSS_ID(Namespace.CSS_ID);

    public enum Namespace {
        TYPE, VARIABLE, CONSTRUCTOR, METHOD, MODEL, TEMPLATE, TEMPLATE_VARIABLE, CSS_CLASS, CSS_ID
    }

    private final Namespace namespace;

    SymbolKind(Namespace namespace) {
        this.namespace = namespace;
    }

    public Namespace namespace() {
        return namespace;
    }
}