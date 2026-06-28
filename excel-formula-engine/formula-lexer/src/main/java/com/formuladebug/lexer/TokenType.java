package com.formuladebug.lexer;

public enum TokenType {
    NUMBER,
    STRING,
    BOOLEAN,
    ERROR_LITERAL,
    CELL_REF,
    FUNCTION_NAME,
    OPERATOR,
    OPEN_PAREN,
    CLOSE_PAREN,
    COMMA,
    COLON,
    EXCLAIM,
    OPEN_BRACE,
    CLOSE_BRACE,
    OPEN_BRACKET,
    CLOSE_BRACKET,
    SEMICOLON,
    PERCENT,
    AMPERSAND,
    CARET,
    IDENTIFIER,
    WORKBOOK_REF,
    WHITESPACE,
    EOF
}
