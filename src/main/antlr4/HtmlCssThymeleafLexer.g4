lexer grammar HtmlCssThymeleafLexer;

@header {
package com.compiler.antlr.template;
}

// ======================================================================
// HTML (default mode and its sub-modes)
// ======================================================================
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

// ======================================================================
// Thymeleaf expressions
// ======================================================================
mode TH_MODE;

// ============ Expression openers (each closes with RBRACE) ============
TH_DOLLAR_LBRACE : '${' ;   // variable expression   ${product.name}
TH_STAR_LBRACE   : '*{' ;   // selection expression  *{name}
TH_AT_LBRACE     : '@{' ;   // link expression       @{/product/{id}(id=${p.id})}
TH_HASH_LBRACE   : '#{' ;   // message expression    #{home.title}
TH_TILDE_LBRACE  : '~{' ;   // fragment expression   ~{layout :: header}

// ============ Brackets / punctuation ============
TH_LBRACE   : '{' ;
TH_RBRACE   : '}' ;
TH_LPAREN   : '(' ;
TH_RPAREN   : ')' ;
TH_LBRACK   : '[' ;
TH_RBRACK   : ']' ;
TH_COMMA    : ',' ;
TH_SEMI     : ';' ;
TH_DCOLON   : '::' ;        // fragment separator (before COLON: longest match)
TH_COLON    : ':' ;
TH_ELVIS    : '?:' ;        // default operator  a ?: b
TH_SAFE_NAV : '?.' ;        // safe navigation   user?.name
TH_QUESTION : '?' ;
TH_DOT      : '.' ;
TH_PIPE     : '|' ;         // literal substitution |Hello ${name}|
TH_HASH     : '#' ;         // utility objects   #lists, #strings
TH_AT       : '@' ;         // bean reference    ${@myBean.run()}
TH_TILDE    : '~' ;         // server-relative link prefix
TH_AMP      : '&' ;         // query string in URLs
TH_UNDERSCORE : '_' ;       // no-operation token

// ============ Operators ============
TH_EQ     : '==' ;
TH_NE     : '!=' ;
TH_GE     : '>=' ;
TH_LE     : '<=' ;
TH_GT     : '>' ;
TH_LT     : '<' ;
TH_ASSIGN : '=' ;
TH_PLUS   : '+' ;
TH_MINUS  : '-' ;
TH_STAR   : '*' ;
TH_SLASH  : '/' ;
TH_PERCENT: '%' ;
TH_NOT_OP : '!' ;

// ============ Keywords (MUST come before IDENTIFIER) ============
TH_AND   : 'and' ;
TH_OR    : 'or' ;
TH_NOT   : 'not' ;
TH_EQ_W  : 'eq' ;
TH_NE_W  : 'neq' | 'ne' ;
TH_GT_W  : 'gt' ;
TH_LT_W  : 'lt' ;
TH_GE_W  : 'ge' ;
TH_LE_W  : 'le' ;
TH_DIV   : 'div' ;
TH_MOD   : 'mod' ;
TH_TRUE  : 'true' ;
TH_FALSE : 'false' ;
TH_NULL  : 'null' ;
TH_NEW : 'new' ;       // new java.util.Date()
TH_STATIC_T : 'T' ;         // T(java.lang.Math)

// ============ Literals ============
TH_STRING : '\'' ( ~['\\\r\n] | '\\' . )* '\''
    | '"'  ( ~["\\\r\n] | '\\' . )* '"';
TH_DECIMAL : [0-9]+ '.' [0-9]+ ;
TH_INTEGER : [0-9]+ ;

// ============ Identifier ============
TH_IDENTIFIER : [a-zA-Z_] [a-zA-Z0-9_]* ;

// ============ Whitespace ============
TH_WS : [ \t\r\n]+ -> skip ;

// Catch-all so unknown chars (e.g. Arabic/other text in plain literals) don't crash the lexer
TH_OTHER : . ;

// ======================================================================
// CSS
// ======================================================================
mode CSS_MODE;

// Multi-character attribute operators must appear before their one-character
// parts so ANTLR emits a single token for operators such as "^=".
CSS_INCLUDES        : '~=';
CSS_DASH_MATCH      : '|=';
CSS_PREFIX_MATCH    : '^=';
CSS_SUFFIX_MATCH    : '$=';
CSS_SUBSTRING_MATCH : '*=';

CSS_LBRACE      : '{';
CSS_RBRACE      : '}';
CSS_LBRACKET    : '[';
CSS_RBRACKET    : ']';
CSS_COLON       : ':';
CSS_SEMICOLON   : ';';
CSS_COMMA       : ',';
CSS_DOT         : '.';
CSS_LPAREN      : '(';
CSS_RPAREN      : ')';
CSS_PERCENT     : '%';
CSS_STAR        : '*';
CSS_GREATER     : '>';
CSS_PLUS        : '+';
CSS_TILDE       : '~';
CSS_SLASH       : '/';
CSS_MINUS       : '-';
CSS_BANG        : '!';
CSS_EQUALS      : '=';

// An id selector and a hexadecimal color have the same lexical shape. The
// parser decides which meaning applies from the surrounding grammar rule.
CSS_HASH_VALUE
    : '#' [a-zA-Z0-9_-]+
    ;

CSS_STRING
    : '"' ('\\' . | ~["\\\r\n])* '"'
    | '\'' ('\\' . | ~['\\\r\n])* '\''
    ;

CSS_NUMBER
    : [0-9]+ ('.' [0-9]+)?
    | '.' [0-9]+
    ;

// Keeping IMPORTANT separate lets the parser accept only !important, rather
// than silently accepting arbitrary constructs such as !foo.
CSS_IMPORTANT
    : [iI] [mM] [pP] [oO] [rR] [tT] [aA] [nN] [tT]
    ;

// Covers ordinary identifiers, vendor-prefixed names and custom properties.
CSS_IDENT
    : [a-zA-Z_] [a-zA-Z0-9_-]*
    | '-' [a-zA-Z_] [a-zA-Z0-9_-]*
    | '--' [a-zA-Z0-9_-]+
    ;

// Whitespace and comments are intentionally not skipped. A parser cannot
// recognize a descendant selector (".card p") after that information is lost.
CSS_COMMENT
    : '/*' .*? '*/'
    ;

CSS_WS
    : [ \t\r\n]+
    ;