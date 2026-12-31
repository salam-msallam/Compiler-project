lexer grammar HtmlLexer;

@header {
package com.compiler.antlr.html;
}

@members {
    private boolean firstName;
    private boolean closing;
    private boolean styleOpening;

    private void readName() {
        if (firstName) {
            styleOpening = !closing && "style".equalsIgnoreCase(getText());
            firstName = false;
        } else {
            setType(NAME);
        }
    }

    // Called just after consuming '<'.
    private boolean styleEndAhead() {
        if (_input.LA(1) != '/') return false;
        String name = "style";
        for (int i = 0; i < name.length(); i++) {
            int c = _input.LA(i + 2);
            if (c != name.charAt(i) && c != Character.toUpperCase(name.charAt(i))) return false;
        }
        int c = _input.LA(7);
        return c == '>' || c == ' ' || c == '\t' || c == '\r' || c == '\n';
    }
}

// =====================================
// 1. HTML Comments
// =====================================

COMMENT
    : '<!--' .*? '-->'
    ;

// =====================================
// 2. HTML5 DOCTYPE
// =====================================

DOCTYPE
    : '<!' [dD][oO][cC][tT][yY][pP][eE] .*? '>'
    ;

// =====================================
// 3. Opening Tag
// =====================================

TAG_OPEN
    : '<' {firstName = true; closing = false; styleOpening = false;} -> pushMode(TAG_MODE)
    ;

// =====================================
// 4. Whitespace outside tags
// =====================================

WS
    : [ \t\r\n]+ -> skip
    ;

// =====================================
// 5. Text outside tags
// =====================================

TEXT
    : ~[<]+
    ;

// =====================================
// 6. Tag Mode
// =====================================

mode TAG_MODE;

TAG_CLOSE_OPEN
    : '/' {firstName = true; closing = true; styleOpening = false;}
    ;

// Void tag names take precedence over generic NAME
VOID_TAG_NAME
    : ( [iI][nN][pP][uU][tT]
    | [bB][rR]
    | [iI][mM][gG]
    | [hH][rR]
    | [mM][eE][tT][aA]
    | [lL][iI][nN][kK]
    | [aA][rR][eE][aA]
    | [bB][aA][sS][eE]
    | [cC][oO][lL]
    | [eE][mM][bB][eE][dD]
    | [sS][oO][uU][rR][cC][eE]
    | [tT][rR][aA][cC][kK]
    | [wW][bB][rR] ) {readName();}
    ;

NAME
    : [a-zA-Z] [a-zA-Z0-9:_-]* {readName();}
    ;

TAG_WS
    : [ \t\r\n]+ -> skip
    ;

EQUALS
    : '=' -> pushMode(ATTR_VALUE_MODE)
    ;

SELF_CLOSE
    : '/>' -> popMode
    ;

TAG_CLOSE
    : '>' {popMode(); if (styleOpening) pushMode(STYLE_MODE);}
    ;

// =====================================
// 7. Attribute Value Mode
// =====================================

mode ATTR_VALUE_MODE;

DOUBLE_QUOTED_STRING
    : '"' ~["]* '"' -> popMode
    ;

SINGLE_QUOTED_STRING
    : '\'' ~[']* '\'' -> popMode
    ;

UNQUOTED_VALUE
    : ~[ \t\r\n"'`=<>]+ -> popMode
    ;

ATTR_WS
    : [ \t\r\n]+ -> skip
    ;


mode STYLE_MODE;

STYLE_TEXT
    : (~[<] | '<' {!styleEndAhead()}?)+ -> type(TEXT)
    ;

STYLE_END_OPEN
    : '<' -> type(TAG_OPEN), mode(TAG_MODE)
    ;
