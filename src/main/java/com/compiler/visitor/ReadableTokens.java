package com.compiler.visitor;

import java.util.regex.Pattern;
import java.util.Map;

/**
 * Makes parser messages readable again. ANTLR drops the quoted form of a literal (':') when
 * two tokens of one lexer use it, and prints the token name (CSS_COLON) instead.
 */
public final class ReadableTokens {
    private static final Map<String, String> LITERALS = Map.ofEntries(
        Map.entry("EQUALS", "'='"),
        Map.entry("SELF_CLOSE", "'/>'"),
        Map.entry("STYLE_END_OPEN", "'<'"),
        Map.entry("TH_DOLLAR_LBRACE", "'${'"),
        Map.entry("TH_STAR_LBRACE", "'*{'"),
        Map.entry("TH_AT_LBRACE", "'@{'"),
        Map.entry("TH_HASH_LBRACE", "'#{'"),
        Map.entry("TH_TILDE_LBRACE", "'~{'"),
        Map.entry("TH_LBRACE", "'{'"),
        Map.entry("TH_RBRACE", "'}'"),
        Map.entry("TH_LPAREN", "'('"),
        Map.entry("TH_RPAREN", "')'"),
        Map.entry("TH_LBRACK", "'['"),
        Map.entry("TH_RBRACK", "']'"),
        Map.entry("TH_COMMA", "','"),
        Map.entry("TH_SEMI", "';'"),
        Map.entry("TH_DCOLON", "'::'"),
        Map.entry("TH_COLON", "':'"),
        Map.entry("TH_ELVIS", "'?:'"),
        Map.entry("TH_SAFE_NAV", "'?.'"),
        Map.entry("TH_QUESTION", "'?'"),
        Map.entry("TH_DOT", "'.'"),
        Map.entry("TH_PIPE", "'|'"),
        Map.entry("TH_HASH", "'#'"),
        Map.entry("TH_AT", "'@'"),
        Map.entry("TH_TILDE", "'~'"),
        Map.entry("TH_AMP", "'&'"),
        Map.entry("TH_UNDERSCORE", "'_'"),
        Map.entry("TH_EQ", "'=='"),
        Map.entry("TH_NE", "'!='"),
        Map.entry("TH_GE", "'>='"),
        Map.entry("TH_LE", "'<='"),
        Map.entry("TH_GT", "'>'"),
        Map.entry("TH_LT", "'<'"),
        Map.entry("TH_ASSIGN", "'='"),
        Map.entry("TH_PLUS", "'+'"),
        Map.entry("TH_MINUS", "'-'"),
        Map.entry("TH_STAR", "'*'"),
        Map.entry("TH_SLASH", "'/'"),
        Map.entry("TH_PERCENT", "'%'"),
        Map.entry("TH_NOT_OP", "'!'"),
        Map.entry("TH_AND", "'and'"),
        Map.entry("TH_OR", "'or'"),
        Map.entry("TH_NOT", "'not'"),
        Map.entry("TH_EQ_W", "'eq'"),
        Map.entry("TH_GT_W", "'gt'"),
        Map.entry("TH_LT_W", "'lt'"),
        Map.entry("TH_GE_W", "'ge'"),
        Map.entry("TH_LE_W", "'le'"),
        Map.entry("TH_DIV", "'div'"),
        Map.entry("TH_MOD", "'mod'"),
        Map.entry("TH_TRUE", "'true'"),
        Map.entry("TH_FALSE", "'false'"),
        Map.entry("TH_NULL", "'null'"),
        Map.entry("TH_NEW", "'new'"),
        Map.entry("TH_STATIC_T", "'T'"),
        Map.entry("CSS_INCLUDES", "'~='"),
        Map.entry("CSS_DASH_MATCH", "'|='"),
        Map.entry("CSS_PREFIX_MATCH", "'^='"),
        Map.entry("CSS_SUFFIX_MATCH", "'$='"),
        Map.entry("CSS_SUBSTRING_MATCH", "'*='"),
        Map.entry("CSS_LBRACE", "'{'"),
        Map.entry("CSS_RBRACE", "'}'"),
        Map.entry("CSS_LBRACKET", "'['"),
        Map.entry("CSS_RBRACKET", "']'"),
        Map.entry("CSS_COLON", "':'"),
        Map.entry("CSS_SEMICOLON", "';'"),
        Map.entry("CSS_COMMA", "','"),
        Map.entry("CSS_DOT", "'.'"),
        Map.entry("CSS_LPAREN", "'('"),
        Map.entry("CSS_RPAREN", "')'"),
        Map.entry("CSS_PERCENT", "'%'"),
        Map.entry("CSS_STAR", "'*'"),
        Map.entry("CSS_GREATER", "'>'"),
        Map.entry("CSS_PLUS", "'+'"),
        Map.entry("CSS_TILDE", "'~'"),
        Map.entry("CSS_SLASH", "'/'"),
        Map.entry("CSS_MINUS", "'-'"),
        Map.entry("CSS_BANG", "'!'"),
        Map.entry("CSS_EQUALS", "'='")
    );

    private static final Pattern TOKEN = Pattern.compile("\\b(?:TH_|CSS_)[A-Z_]+\\b|\\bEQUALS\\b");

    private ReadableTokens() {}

    public static String in(String message) {
        return TOKEN.matcher(message).replaceAll(match -> {
            String name = match.group();
            String text = LITERALS.getOrDefault(name, name.replaceFirst("^(TH|CSS)_", ""));
            return java.util.regex.Matcher.quoteReplacement(text);
        });
    }
}