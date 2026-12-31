grammar Smoke;

@header {
package com.compiler.antlr.smoke;
}

start
    : 'hello' EOF
    ;

WS
    : [ \t\r\n]+ -> skip
    ;
