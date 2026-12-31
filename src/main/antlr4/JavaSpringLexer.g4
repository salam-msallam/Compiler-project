lexer grammar JavaSpringLexer;

@header {
package com.compiler.antlr.java;
}

// ==========================================
// Some Notes:
//   1. First Match
//   2.
// ==========================================

// ==========================================
// 1. (Structure & Modifiers)
// ==========================================
PACKAGE     : 'package';
IMPORT      : 'import';
CLASS       : 'class';
INTERFACE   : 'interface';
EXTENDS     : 'extends';
IMPLEMENTS  : 'implements';

PUBLIC      : 'public';
PRIVATE     : 'private';
PROTECTED   : 'protected';
STATIC      : 'static';
FINAL       : 'final';
ABSTRACT    : 'abstract';

// ==========================================
// 2. (Data Types - Primitives & Common Classes)
// ==========================================
VOID        : 'void';
INT         : 'int';
DOUBLE      : 'double';
FLOAT       : 'float';
LONG        : 'long';
BOOLEAN     : 'boolean';
CHAR        : 'char';
STRING_TYPE : 'String';

// ==========================================
// 3. (Control Flow & Statements)
// ==========================================
IF          : 'if';
ELSE        : 'else';
FOR         : 'for';
WHILE       : 'while';
RETURN      : 'return';
NEW         : 'new';
THIS        : 'this';
SUPER       : 'super';
TRY         : 'try';
CATCH       : 'catch';
THROW       : 'throw';
THROWS      : 'throws';

// ==========================================
// 4. (Literals)
// ==========================================
BOOL_LITERAL: 'true' | 'false';
NULL_LITERAL: 'null';

// Numbers
DECIMAL_LITERAL : [0-9]+;
FLOAT_LITERAL   : [0-9]+ '.' [0-9]+ [fFdD]?
                | '.' [0-9]+ [fFdD]?
                | [0-9]+ [fFdD];

// Strings
STRING_LITERAL  : '"' (~["\\\r\n] | EscapeSequence)* '"';
CHAR_LITERAL    : '\'' (~['\\\r\n] | EscapeSequence) '\'';

// ==========================================
// 5. (Separators & Delimiters)
// ==========================================
LPAREN      : '(';
RPAREN      : ')';
LBRACE      : '{';
RBRACE      : '}';
LBRACK      : '[';
RBRACK      : ']';
SEMI        : ';';
COMMA       : ',';
DOT         : '.';
COLON       : ':';
AT          : '@'; // (Spring Boot Annotations)

// ==========================================
// 6. (Operators)
// ==========================================
ASSIGN      : '=';
GT          : '>'; // (Generics)
LT          : '<';
BANG        : '!';
QUESTION    : '?';

EQ          : '==';
LE          : '<=';
GE          : '>=';
NOTEQ       : '!=';
AND         : '&&';
OR          : '||';
INC         : '++';
DEC         : '--';

ADD         : '+';
SUB         : '-';
MUL         : '*'; // (Import)
DIV         : '/';
MOD         : '%';

ADD_ASSIGN  : '+=';
SUB_ASSIGN  : '-=';
MUL_ASSIGN  : '*=';
DIV_ASSIGN  : '/=';

// ==========================================
// 6.5 (Spring Boot Annotations & MVC Methods)
// Placed ABOVE IDENTIFIER so First-Match rule prioritizes them
// ==========================================
CONTROLLER      : 'Controller';             // <--- ADDED
GET_MAPPING     : 'GetMapping';             // <--- ADDED
POST_MAPPING    : 'PostMapping';            // <--- ADDED
REQUEST_MAPPING : 'RequestMapping';         // <--- ADDED
REQUEST_PARAM   : 'RequestParam';           // <--- ADDED
MODEL_ATTRIBUTE : 'ModelAttribute';         // <--- ADDED
AUTOWIRED       : 'Autowired';              // <--- ADDED

// Tokenized so the parser can build a dedicated AST node for model.addAttribute(...).
// It is also accepted anywhere a normal method name is allowed (see the method-call expressions).
ADD_ATTRIBUTE   : 'addAttribute';

// ==========================================
// 7. (Identifiers)
// ==========================================
IDENTIFIER  : Letter (Letter | Digit)*;

// ==========================================
// 8. (Whitespace & Comments)
// ==========================================
WS          : [ \t\r\n\u000C]+ -> skip;
COMMENT     : '/*' .*? '*/'    -> skip;
LINE_COMMENT: '//' ~[\r\n]*    -> skip;

// ==========================================
// 9. (Fragments)
// ==========================================
fragment EscapeSequence
    : '\\' [btnfr"'\\]
    | '\\' ([0-3]? [0-7])? [0-7]
    | '\\' 'u'+ HexDigit HexDigit HexDigit HexDigit
    ;

fragment HexDigit
    : [0-9a-fA-F]
    ;

fragment Letter
: [a-zA-Z$_]
;

fragment Digit
    : [0-9]
    ;
