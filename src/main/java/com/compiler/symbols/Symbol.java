package com.compiler.symbols;

import java.util.Objects;

/**
 * One declared (or used) name.
 *
 * @param name      the name as written in the source
 * @param kind      what the name refers to
 * @param type      declared or inferred type, or {@link #UNKNOWN_TYPE}
 * @param line      one-based source line
 * @param signature distinguishes overloads, e.g. {@code save(Product)}; equals name otherwise
 */
public record Symbol(String name, SymbolKind kind, String type, int line, String signature) {
    public static final String UNKNOWN_TYPE = "unknown";

    public Symbol {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(kind, "kind");
        type = type == null ? UNKNOWN_TYPE : type;
        signature = signature == null ? name : signature;
    }

    public Symbol(String name, SymbolKind kind, String type, int line) {
        this(name, kind, type, line, name);
    }

    public Symbol withType(String newType) {
        return new Symbol(name, kind, newType, line, signature);
    }
}