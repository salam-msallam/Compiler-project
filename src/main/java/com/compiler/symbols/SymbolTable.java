package com.compiler.symbols;

import java.util.*;

/** Scope tree plus the helpers to add, search, update, remove and query symbols. */
public final class SymbolTable {
    private final Scope global = new Scope("global", ScopeKind.GLOBAL, 0, null);
    private final List<String> errors = new ArrayList<>();
    private Scope current = global;

    // ---------- scopes ----------

    public Scope enterScope(String name, ScopeKind kind, int line) {
        current = new Scope(name, kind, line, current);
        return current;
    }

    public void exitScope() {
        if(current == global) {
            throw new IllegalStateException("cannot exit the global scope");
        }
        current = current.getParent();
    }

    public Scope getGlobalScope() {
        return global;
    }

    public Scope getCurrentScope() {
        return current;
    }

    // ---------- add ----------

    /** Adds to the current scope. Returns false and records an error on a duplicate. */
    public boolean add(Symbol symbol) {
        Optional<Symbol> previous = findConflict(symbol);
        if(previous.isPresent()) {
            errors.add("Line " + symbol.line() + ": duplicate declaration of '" + symbol.signature()
                + "' in " + current.getFullName()
                + " (first declared at line " + previous.get().line() + ")");
            return false;
        }
        current.put(symbol);
        return true;
    }

    /** For names that may legally repeat (template variables, CSS selectors). */
    public void addIfAbsent(Symbol symbol) {
        if(current.findLocal(symbol.name(), symbol.kind().namespace()).isEmpty()) {
            current.put(symbol);
        }
    }

    private Optional<Symbol> findConflict(Symbol symbol) {
        SymbolKind.Namespace namespace = symbol.kind().namespace();
        for(Scope scope = current; scope != null; scope = scope.getParent()) {
            Optional<Symbol> found = scope.getSymbols().stream().filter(s -> s.kind()
                .namespace() == namespace && s.signature().equals(symbol.signature())).findFirst();
            if(found.isPresent()) {
                return found;
            }
            // Java forbids re-declaring a local of an enclosing block, but allows hiding a field.
            boolean continueToParent = namespace == SymbolKind.Namespace.VARIABLE && scope.getKind() == ScopeKind.BLOCK;
            if(!continueToParent) {
                break;
            }
        }
        return Optional.empty();
    }

    // ---------- search ----------

    /** Searches from the current scope upwards. */
    public Optional<Symbol> lookup(String name, SymbolKind kind) {
        return current.resolve(name, kind.namespace());
    }

    /** Searches the current scope only. */
    public Optional<Symbol> lookupLocal(String name, SymbolKind kind) {
        return current.findLocal(name, kind.namespace());
    }

    // ---------- update / remove ----------

    /** Changes the type of the nearest matching symbol. */
    public boolean update(String name, SymbolKind kind, String newType) {
        for(Scope scope = current; scope != null; scope = scope.getParent()) {
            Optional<Symbol> found = scope.findLocal(name, kind.namespace());
            if(found.isPresent()) {
                scope.replace(found.get(), found.get().withType(newType));
                return true;
            }
        }
        return false;
    }

    /** Removes a symbol from the current scope. */
    public boolean remove(String name, SymbolKind kind) {
        return current.findLocal(name, kind.namespace()).map(current::delete).orElse(false);
    }

    // ---------- queries ----------

    public List<Symbol> queryByKind(SymbolKind kind) {
        List<Symbol> result = new ArrayList<>();
        for(Scope scope : allScopes()) {
            scope.getSymbols().stream().filter(s -> s.kind() == kind).forEach(result::add);
        }
        return result;
    }

    /** Symbols declared directly in the scope with this full name; empty if there is none. */
    public List<Symbol> queryByScope(String fullName) {
        return findScope(fullName).map(Scope::getSymbols).orElse(List.of());
    }

    public Optional<Scope> findScope(String fullName) {
        return allScopes().stream().filter(s -> s.getFullName().equals(fullName)).findFirst();
    }

    /** Every scope, parents before children. */
    public List<Scope> allScopes() {
        List<Scope> scopes = new ArrayList<>();
        collect(global, scopes);
        return scopes;
    }

    private static void collect(Scope scope, List<Scope> into) {
        into.add(scope);
        scope.getChildren().forEach(child -> collect(child, into));
    }

    public List<String> getErrors() {
        return Collections.unmodifiableList(errors);
    }
}