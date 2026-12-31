package com.compiler.symbols;

import java.util.*;

public final class Scope {
    private final String name;
    private final ScopeKind kind;
    private final int line;
    private final Scope parent;
    private final List<Scope> children = new ArrayList<>();
    private final List<Symbol> symbols = new ArrayList<>();

    Scope(String name, ScopeKind kind, int line, Scope parent) {
        this.name = name;
        this.kind = kind;
        this.line = line;
        this.parent = parent;
        if(parent != null) {
            parent.children.add(this);
        }
    }

    public String getName() {
        return name;
    }

    public ScopeKind getKind() {
        return kind;
    }

    public int getLine() {
        return line;
    }

    public Scope getParent() {
        return parent;
    }

    public List<Scope> getChildren() {
        return Collections.unmodifiableList(children);
    }

    public List<Symbol> getSymbols() {
        return Collections.unmodifiableList(symbols);
    }

    /** Dotted path from the root, e.g. {@code global.ProductController.listProducts(Model)}. */
    public String getFullName() {
        return parent == null ? name : parent.getFullName() + "." + name;
    }

    /** Searches this scope only. */
    public Optional<Symbol> findLocal(String symbolName, SymbolKind.Namespace namespace) {
        return symbols.stream().filter(s -> s.name().equals(symbolName) &&
            s.kind().namespace() == namespace).findFirst();
    }

    /** Searches this scope, then every parent up to the global scope. */
    public Optional<Symbol> resolve(String symbolName, SymbolKind.Namespace namespace) {
        for(Scope scope = this; scope != null; scope = scope.parent) {
            Optional<Symbol> found = scope.findLocal(symbolName, namespace);
            if(found.isPresent()) {
                return found;
            }
        }
        return Optional.empty();
    }

    void put(Symbol symbol) {
        symbols.add(symbol);
    }

    void replace(Symbol oldSymbol, Symbol newSymbol) {
        symbols.set(symbols.indexOf(oldSymbol), newSymbol);
    }

    boolean delete(Symbol symbol) {
        return symbols.remove(symbol);
    }
}