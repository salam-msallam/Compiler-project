package com.compiler.analysis;

/** What one {@code return} statement of a handler method leads to. */
public record ViewReference(String name, int line, Kind kind) {

    public enum Kind {
        /** A template name, e.g. {@code return "products/list";}. */
        TEMPLATE,
        /** Another request instead of a template: {@code redirect:} or {@code forward:}. */
        REDIRECT,
        /** An expression whose value is not known before running the program. */
        DYNAMIC
    }
}
