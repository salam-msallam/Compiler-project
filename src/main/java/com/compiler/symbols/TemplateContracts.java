package com.compiler.symbols;

import java.util.List;

/**
 * What the symbol table needs from the HTML/Thymeleaf/CSS nodes. The node classes stay free in
 * their design; they only implement the matching interface.
 */
public final class TemplateContracts {
    private TemplateContracts() {}

    /** Implemented by TemplateNode (one per HTML file). */
    public interface Template {
        /** Path under templates/ without ".html", e.g. "products/list". */
        String getTemplateName();
    }

    /** Implemented by ElementNode. */
    public interface Loop {
        /** Names declared by th:each on this element ("p" or "p","stat"); empty if none. */
        List<String> getLoopVariables();
    }

    /** Implemented by VariableExprNode, i.e. ${...} only (not *{...}). */
    public interface VariableUse {
        /** Root names used: ${product.name} gives "product". */
        List<String> getVariableNames();
    }

    /** Implemented by CssRuleNode. */
    public interface CssRule {
        /** The selector as written, e.g. "div.card > #main:hover". */
        String getSelectorText();
    }
}