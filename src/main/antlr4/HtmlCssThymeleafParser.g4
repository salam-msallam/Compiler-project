parser grammar HtmlCssThymeleafParser;

@header {
package com.compiler.antlr.template;
}

options {
    tokenVocab = HtmlCssThymeleafLexer;
}

// ======================================================================
// HTML
// ======================================================================
// =====================================
// 1. HTML Document
// =====================================
document
    : DOCTYPE? content* EOF
    ;

// =====================================
// 2. Document Content
// =====================================
content
    : element
    | TEXT
    | COMMENT
    ;

// =====================================
// 3. HTML Elements
// =====================================
element
    : normalElement
    | selfClosingElement
    | voidElement
    ;

// =====================================
// 4. Normal Element
// Example: <p>Hello</p>
// =====================================
normalElement
    : openTag content* closeTag
    ;

// =====================================
// 5. Opening Tag
// Example: <div class="box">
// =====================================
openTag
    : TAG_OPEN tagName attribute* TAG_CLOSE
    ;

// =====================================
// 6. Closing Tag
// Example: </div>
// =====================================
closeTag
    : TAG_OPEN TAG_CLOSE_OPEN tagName TAG_CLOSE
    ;

// =====================================
// 7. Self Closing Element
// Example: <br/>
// =====================================
selfClosingElement
    : TAG_OPEN tagName attribute* SELF_CLOSE
    ;

// =====================================
// 8. Void Element (Elements without closing tag like <input disabled>)
// =====================================
voidElement
    : TAG_OPEN VOID_TAG_NAME attribute* TAG_CLOSE
    ;

// =====================================
// 9. Tag Name Rule (Accepts both regular and void tag names)
// =====================================
tagName
    : NAME
    | VOID_TAG_NAME
    ;

// =====================================
// 10. HTML Attributes
// =====================================
attribute
    : NAME (EQUALS attributeValue)?
    ;

// =====================================
// 11. Attribute Values
// =====================================
attributeValue
    : DOUBLE_QUOTED_STRING
    | SINGLE_QUOTED_STRING
    | UNQUOTED_VALUE
    ;

// ======================================================================
// Thymeleaf
// ======================================================================
// =====================================================================
//  Entry points: the analyzer picks one according to the attribute name
// =====================================================================
exprAttr     : expr EOF ;                                   // th:text th:utext th:if th:unless th:value th:href th:src th:action th:object th:field th:classappend ...
eachAttr     : word (TH_COMMA word)? TH_COLON expr EOF ;          // th:each="p, stat : ${products}"
withAttr     : assignment (TH_COMMA assignment)* EOF ;         // th:with / th:attr  ->  a=${x}, b=@{/y}
fragmentAttr : (fragmentExpr | fragmentSpec) EOF ;          // th:insert / th:replace / th:include

assignment   : word TH_ASSIGN expr ;

// =====================================================================
//  Expressions (alternative order = precedence, highest first)
// =====================================================================
expr
    // ---- postfix ----
    : expr TH_DOT word TH_LPAREN args? TH_RPAREN                  # MethodCall
    | expr TH_SAFE_NAV word TH_LPAREN args? TH_RPAREN             # SafeMethodCall
    | expr TH_SAFE_NAV word                                 # SafeMemberAccess
    | expr TH_DOT word                                      # MemberAccess
    | expr TH_LBRACK expr TH_RBRACK                            # IndexAccess
    // ---- unary ----
    | op=(TH_MINUS | TH_NOT_OP | TH_NOT) expr                     # UnaryExpr
    // ---- binary ----
    | expr op=(TH_STAR | TH_SLASH | TH_PERCENT | TH_DIV | TH_MOD) expr  # MulDivExpr
    | expr op=(TH_PLUS | TH_MINUS) expr                        # AddSubExpr
    | expr op=(TH_GT | TH_LT | TH_GE | TH_LE | TH_GT_W | TH_LT_W | TH_GE_W | TH_LE_W) expr  # RelationalExpr
    | expr op=(TH_EQ | TH_NE | TH_EQ_W | TH_NE_W) expr               # EqualityExpr
    | expr TH_AND expr                                      # AndExpr
    | expr TH_OR expr                                       # OrExpr
    // ---- conditional ----
    | <assoc=right> expr TH_QUESTION expr TH_COLON expr        # TernaryExpr
    | <assoc=right> expr TH_QUESTION expr                   # IfThenExpr
    | <assoc=right> expr TH_ELVIS expr                      # ElvisExpr
    // ---- Thymeleaf expression kinds ----
    | variableExpr                                       # VariableAlt
    | selectionExpr                                      # SelectionAlt
    | messageExpr                                        # MessageAlt
    | linkExpr                                           # LinkAlt
    | fragmentExpr                                       # FragmentAlt
    | literalSubst                                       # LiteralSubstAlt
    // ---- primaries ----
    | staticType                                         # StaticTypeAlt
    | TH_NEW word (TH_DOT word)* TH_LPAREN args? TH_RPAREN           # NewObject
    | TH_HASH word                                          # UtilityObject    // #lists, #strings, #dates
    | TH_AT word                                            # BeanRef          // @myBean
    | TH_IDENTIFIER                                         # VarRef
    | TH_STRING                                             # StringLit
    | TH_INTEGER                                            # IntLit
    | TH_DECIMAL                                            # DecimalLit
    | op=(TH_TRUE | TH_FALSE)                                  # BoolLit
    | TH_NULL                                               # NullLit
    | TH_UNDERSCORE                                         # NoOp
    | TH_LPAREN expr TH_RPAREN                                 # ParenExpr
    ;

args : expr (TH_COMMA expr)* ;

// ----- ${...}  *{...} -----
variableExpr  : TH_DOLLAR_LBRACE expr TH_RBRACE ;
selectionExpr : TH_STAR_LBRACE expr TH_RBRACE ;

// ----- #{home.title(arg1, arg2)} -----
messageExpr   : TH_HASH_LBRACE messageKey (TH_LPAREN args? TH_RPAREN)? TH_RBRACE ;
messageKey    : word (TH_DOT word)* ;

// ----- @{/product/{id}(id=${p.id}, q='x')} -----
linkExpr      : TH_AT_LBRACE urlPath (TH_LPAREN linkParams? TH_RPAREN)? TH_RBRACE ;
linkParams    : linkParam (TH_COMMA linkParam)* ;
linkParam     : word TH_ASSIGN expr ;
urlPath       : urlPart+ ;
urlPart
    : TH_SLASH | TH_DOT | TH_MINUS | TH_TILDE | TH_COLON | TH_QUESTION | TH_ASSIGN | TH_AMP | TH_HASH
    | TH_UNDERSCORE | TH_INTEGER | TH_DECIMAL
    | word
    | pathVar                      // {id}
    | variableExpr                 // @{${base}/x}
    ;
pathVar       : TH_LBRACE word TH_RBRACE ;

// ----- ~{layout :: header(arg)} -----
fragmentExpr  : TH_TILDE_LBRACE fragmentSpec TH_RBRACE ;
fragmentSpec
    : templateName (TH_DCOLON word (TH_LPAREN args? TH_RPAREN)?)?
    | TH_DCOLON word (TH_LPAREN args? TH_RPAREN)?
    ;
templateName  : TH_STRING | word ((TH_SLASH | TH_DOT | TH_MINUS) word)* ;

// ----- |Hello ${name}!| -----
literalSubst  : TH_PIPE substPart* TH_PIPE ;
substPart
    : variableExpr | selectionExpr | messageExpr | linkExpr
    | substText
    ;
substText     : ~(TH_PIPE | TH_DOLLAR_LBRACE | TH_STAR_LBRACE | TH_HASH_LBRACE | TH_AT_LBRACE | TH_TILDE_LBRACE) ;

// ----- T(java.lang.Math) -----
staticType    : TH_STATIC_T TH_LPAREN word (TH_DOT word)* TH_RPAREN ;

// ----- a name that may also be spelled like a keyword (p.new, /product/new, mod=1 ...) -----
word
    : TH_IDENTIFIER
    | TH_AND | TH_OR | TH_NOT | TH_EQ_W | TH_NE_W | TH_GT_W | TH_LT_W | TH_GE_W | TH_LE_W
    | TH_DIV | TH_MOD | TH_TRUE | TH_FALSE | TH_NULL | TH_NEW | TH_STATIC_T
    ;

// ======================================================================
// CSS
// ======================================================================
stylesheet
    : spacing cssRule* EOF
    ;

cssRule
    : selectorList spacing CSS_LBRACE spacing declarationList? CSS_RBRACE spacing
    ;

selectorList
    : complexSelector (spacing CSS_COMMA spacing complexSelector)*
    ;

complexSelector
    : compoundSelector (combinator compoundSelector)*
    ;

// Required whitespace is a descendant combinator. Whitespace around an
// explicit combinator is optional.
combinator
    : spacing explicitCombinator spacing
    | requiredSpacing
    ;

explicitCombinator
    : CSS_GREATER
    | CSS_PLUS
    | CSS_TILDE
    ;

compoundSelector
    : typeSelector simpleSelector*
    | simpleSelector+
    ;

typeSelector
    : identifier
    | CSS_STAR
    ;

simpleSelector
    : classSelector
    | idSelector
    | attributeSelector
    | pseudoSelector
    ;

classSelector
    : CSS_DOT identifier
    ;

idSelector
    : CSS_HASH_VALUE
    ;

attributeSelector
    : CSS_LBRACKET spacing identifier
      (spacing attributeOperator spacing cssAttributeValue)?
      spacing CSS_RBRACKET
    ;

attributeOperator
    : CSS_EQUALS
    | CSS_INCLUDES
    | CSS_DASH_MATCH
    | CSS_PREFIX_MATCH
    | CSS_SUFFIX_MATCH
    | CSS_SUBSTRING_MATCH
    ;

cssAttributeValue
    : identifier
    | CSS_STRING
    | CSS_NUMBER
    | CSS_HASH_VALUE
    ;

// Supports :hover, ::before, :not(.disabled) and :nth-child(2n + 1).
pseudoSelector
    : CSS_COLON CSS_COLON? identifier
      (CSS_LPAREN spacing pseudoArgument spacing CSS_RPAREN)?
    ;

pseudoArgument
    : selectorList
    | value
    ;

// A semicolon is mandatory between declarations, but optional after the last.
declarationList
    : declaration (spacing CSS_SEMICOLON spacing declaration)*
      spacing CSS_SEMICOLON? spacing
    ;

declaration
    : identifier spacing CSS_COLON spacing value (spacing important)?
    ;

important
    : CSS_BANG spacing CSS_IMPORTANT
    ;

value
    : valueSequence (spacing CSS_COMMA spacing valueSequence)*
    ;

valueSequence
    : valueAtom (spacing valueAtom)*
    ;

valueAtom
    : functionCall
    | CSS_MINUS? CSS_NUMBER (identifier | CSS_PERCENT)?
    | CSS_HASH_VALUE
    | CSS_STRING
    | identifier
    | CSS_SLASH
    | CSS_MINUS
    | CSS_PLUS
    ;

functionCall
    : identifier CSS_LPAREN spacing value? spacing CSS_RPAREN
    ;

// IMPORTANT remains usable as an ordinary CSS name unless it follows '!'.
identifier
    : CSS_IDENT
    | CSS_IMPORTANT
    ;

spacing
    : (CSS_WS | CSS_COMMENT)*
    ;

requiredSpacing
    : (CSS_WS | CSS_COMMENT)+
    ;