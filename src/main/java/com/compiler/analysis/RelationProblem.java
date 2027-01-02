package com.compiler.analysis;

/** A broken relation, or one that could not be checked, with its source location. */
public record RelationProblem(Kind kind, String file, int line, String message) {

    public enum Severity { ERROR, WARNING }

    public enum Kind {
        /** A controller returns a template that does not exist. */
        MISSING_TEMPLATE(Severity.ERROR),
        /** A template uses a variable its controller does not pass. */
        MISSING_VARIABLE(Severity.ERROR),
        /** A template reads a field its object's class does not have. */
        UNKNOWN_FIELD(Severity.ERROR),
        /** The template name is not a literal, so the relation was not checked. */
        UNRESOLVED_VIEW(Severity.WARNING);

        private final Severity severity;

        Kind(Severity severity) {
            this.severity = severity;
        }

        public Severity severity() {
            return severity;
        }
    }

    public String format() {
        return kind.severity() + " " + file + ":" + line + " [" + kind + "] " + message;
    }
}
