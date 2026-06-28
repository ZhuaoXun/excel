package com.formuladebug.lexer;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class Lexer {
    private static final Set<String> ERROR_LITERALS = Set.of(
            "#NULL!", "#DIV/0!", "#VALUE!", "#REF!", "#NAME?", "#NUM!", "#N/A", "#CALC!", "#SPILL!"
    );

    private final String input;
    private int pos;
    private final List<Token> tokens;

    public Lexer(String input) {
        this.input = input;
        this.pos = 0;
        this.tokens = new ArrayList<>();
    }

    public List<Token> tokenize() {
        // Skip leading '=' if present
        if (pos < input.length() && input.charAt(pos) == '=') {
            pos++;
        }

        while (pos < input.length()) {
            char c = input.charAt(pos);

            if (Character.isWhitespace(c)) {
                skipWhitespace();
            } else if (c == '"') {
                readString();
            } else if (c == '#') {
                readErrorLiteral();
            } else if (c == '{') {
                tokens.add(new Token(TokenType.OPEN_BRACE, "{", pos++));
            } else if (c == '}') {
                tokens.add(new Token(TokenType.CLOSE_BRACE, "}", pos++));
            } else if (c == '[') {
                readWorkbookRef();
            } else if (c == '(') {
                tokens.add(new Token(TokenType.OPEN_PAREN, "(", pos++));
            } else if (c == ')') {
                tokens.add(new Token(TokenType.CLOSE_PAREN, ")", pos++));
            } else if (c == ',') {
                tokens.add(new Token(TokenType.COMMA, ",", pos++));
            } else if (c == ':') {
                tokens.add(new Token(TokenType.COLON, ":", pos++));
            } else if (c == ';') {
                tokens.add(new Token(TokenType.SEMICOLON, ";", pos++));
            } else if (c == '!') {
                tokens.add(new Token(TokenType.EXCLAIM, "!", pos++));
            } else if (c == '%') {
                tokens.add(new Token(TokenType.PERCENT, "%", pos++));
            } else if (c == '^') {
                tokens.add(new Token(TokenType.CARET, "^", pos++));
            } else if (c == '&') {
                tokens.add(new Token(TokenType.AMPERSAND, "&", pos++));
            } else if (isOperatorStart(c)) {
                readOperator();
            } else if (Character.isDigit(c) || (c == '.' && pos + 1 < input.length() && Character.isDigit(input.charAt(pos + 1)))) {
                readNumber();
            } else if (c == '\'') {
                readQuotedSheetName();
            } else if (c == '$' || Character.isLetter(c) || c == '_') {
                readIdentifierOrCellRef();
            } else {
                throw new LexerException("Unexpected character: " + c, pos);
            }
        }

        tokens.add(new Token(TokenType.EOF, "", pos));
        return tokens;
    }

    private void skipWhitespace() {
        while (pos < input.length() && Character.isWhitespace(input.charAt(pos))) {
            pos++;
        }
    }

    private void readWorkbookRef() {
        int start = pos;
        pos++; // skip '['
        StringBuilder sb = new StringBuilder();
        while (pos < input.length() && input.charAt(pos) != ']') {
            sb.append(input.charAt(pos));
            pos++;
        }
        if (pos < input.length()) {
            pos++; // skip ']'
        }
        tokens.add(new Token(TokenType.WORKBOOK_REF, sb.toString(), start));
    }

    private void readString() {
        int start = pos;
        pos++; // skip opening quote
        StringBuilder sb = new StringBuilder();
        while (pos < input.length()) {
            char c = input.charAt(pos);
            if (c == '"') {
                if (pos + 1 < input.length() && input.charAt(pos + 1) == '"') {
                    sb.append('"');
                    pos += 2;
                } else {
                    pos++;
                    break;
                }
            } else {
                sb.append(c);
                pos++;
            }
        }
        tokens.add(new Token(TokenType.STRING, sb.toString(), start));
    }

    private void readErrorLiteral() {
        int start = pos;
        for (String err : ERROR_LITERALS) {
            if (input.regionMatches(true, pos, err, 0, err.length())) {
                tokens.add(new Token(TokenType.ERROR_LITERAL, err, start));
                pos += err.length();
                return;
            }
        }
        throw new LexerException("Invalid error literal", pos);
    }

    private boolean isOperatorStart(char c) {
        return c == '+' || c == '-' || c == '*' || c == '/' || c == '=' || c == '<' || c == '>';
    }

    private void readOperator() {
        int start = pos;
        char c = input.charAt(pos);
        if (c == '<') {
            pos++;
            if (pos < input.length()) {
                if (input.charAt(pos) == '=') { pos++; tokens.add(new Token(TokenType.OPERATOR, "<=", start)); return; }
                if (input.charAt(pos) == '>') { pos++; tokens.add(new Token(TokenType.OPERATOR, "<>", start)); return; }
            }
            tokens.add(new Token(TokenType.OPERATOR, "<", start));
        } else if (c == '>') {
            pos++;
            if (pos < input.length() && input.charAt(pos) == '=') {
                pos++;
                tokens.add(new Token(TokenType.OPERATOR, ">=", start));
            } else {
                tokens.add(new Token(TokenType.OPERATOR, ">", start));
            }
        } else {
            pos++;
            tokens.add(new Token(TokenType.OPERATOR, String.valueOf(c), start));
        }
    }

    private void readNumber() {
        int start = pos;
        StringBuilder sb = new StringBuilder();
        while (pos < input.length() && (Character.isDigit(input.charAt(pos)) || input.charAt(pos) == '.')) {
            sb.append(input.charAt(pos));
            pos++;
        }
        // Handle scientific notation
        if (pos < input.length() && (input.charAt(pos) == 'E' || input.charAt(pos) == 'e')) {
            sb.append(input.charAt(pos));
            pos++;
            if (pos < input.length() && (input.charAt(pos) == '+' || input.charAt(pos) == '-')) {
                sb.append(input.charAt(pos));
                pos++;
            }
            while (pos < input.length() && Character.isDigit(input.charAt(pos))) {
                sb.append(input.charAt(pos));
                pos++;
            }
        }
        tokens.add(new Token(TokenType.NUMBER, sb.toString(), start));
    }

    private void readQuotedSheetName() {
        int start = pos;
        pos++; // skip opening quote
        StringBuilder sb = new StringBuilder();
        while (pos < input.length()) {
            char c = input.charAt(pos);
            if (c == '\'') {
                if (pos + 1 < input.length() && input.charAt(pos + 1) == '\'') {
                    sb.append('\'');
                    pos += 2;
                } else {
                    pos++;
                    break;
                }
            } else {
                sb.append(c);
                pos++;
            }
        }
        tokens.add(new Token(TokenType.IDENTIFIER, sb.toString(), start));
    }

    private void readIdentifierOrCellRef() {
        int start = pos;
        StringBuilder sb = new StringBuilder();

        // Handle $ prefix for absolute references
        boolean hasLeadingDollar = false;
        if (pos < input.length() && input.charAt(pos) == '$') {
            hasLeadingDollar = true;
            sb.append('$');
            pos++;
        }

        // Read letters
        while (pos < input.length() && Character.isLetter(input.charAt(pos))) {
            sb.append(input.charAt(pos));
            pos++;
        }

        // Check for $ before row number
        if (pos < input.length() && input.charAt(pos) == '$') {
            sb.append('$');
            pos++;
        }

        // Read digits
        int digitStart = pos;
        while (pos < input.length() && Character.isDigit(input.charAt(pos))) {
            sb.append(input.charAt(pos));
            pos++;
        }

        String value = sb.toString();

        // Check if it's a boolean
        if (value.equalsIgnoreCase("TRUE") || value.equalsIgnoreCase("FALSE")) {
            tokens.add(new Token(TokenType.BOOLEAN, value.toUpperCase(), start));
            return;
        }

        // Check if it looks like a function name (followed by open paren)
        if (!hasLeadingDollar && digitStart == pos && pos < input.length() && input.charAt(pos) == '(') {
            tokens.add(new Token(TokenType.FUNCTION_NAME, value.toUpperCase(), start));
            return;
        }

        // Check if it's a cell reference pattern (letters + optional $ + digits)
        if (isCellReference(value)) {
            tokens.add(new Token(TokenType.CELL_REF, value, start));
            return;
        }

        // Read remaining identifier characters (for named ranges with digits/underscores)
        while (pos < input.length() && (Character.isLetterOrDigit(input.charAt(pos)) || input.charAt(pos) == '_' || input.charAt(pos) == '.')) {
            sb.append(input.charAt(pos));
            pos++;
        }
        value = sb.toString();

        // Function name check again for longer identifiers
        if (pos < input.length() && input.charAt(pos) == '(') {
            tokens.add(new Token(TokenType.FUNCTION_NAME, value.toUpperCase(), start));
        } else {
            tokens.add(new Token(TokenType.IDENTIFIER, value, start));
        }
    }

    private boolean isCellReference(String value) {
        String upper = value.toUpperCase();
        int i = 0;
        // Optional $
        if (i < upper.length() && upper.charAt(i) == '$') i++;
        // Need at least one letter
        int letterStart = i;
        while (i < upper.length() && upper.charAt(i) >= 'A' && upper.charAt(i) <= 'Z') i++;
        if (i == letterStart) return false;
        String colPart = upper.substring(letterStart, i);
        // Column must be valid (A-XFD)
        if (colPart.length() > 3) return false;
        // Optional $
        if (i < upper.length() && upper.charAt(i) == '$') i++;
        // Need at least one digit
        int digitStart = i;
        while (i < upper.length() && Character.isDigit(upper.charAt(i))) i++;
        if (i == digitStart) return false;
        // Must have consumed everything
        return i == upper.length();
    }
}
