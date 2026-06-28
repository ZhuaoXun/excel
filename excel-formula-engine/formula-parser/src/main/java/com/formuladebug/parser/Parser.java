package com.formuladebug.parser;

import com.formuladebug.ast.Operator;
import com.formuladebug.ast.SourceRange;
import com.formuladebug.ast.node.*;
import com.formuladebug.lexer.Lexer;
import com.formuladebug.lexer.Token;
import com.formuladebug.lexer.TokenType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Parser {
    private final List<Token> tokens;
    private int pos;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
        this.pos = 0;
    }

    public static AstNode parse(String formula) {
        Lexer lexer = new Lexer(formula);
        List<Token> tokens = lexer.tokenize();
        Parser parser = new Parser(tokens);
        return parser.parseFormula();
    }

    public AstNode parseFormula() {
        AstNode node = parseExpression();
        expect(TokenType.EOF);
        return node;
    }

    private AstNode parseExpression() {
        return parseComparison();
    }

    private AstNode parseComparison() {
        int start = currentPosition();
        AstNode left = parseConcatenation();
        while (isComparisonOp()) {
            Operator op = readComparisonOp();
            AstNode right = parseConcatenation();
            left = withRange(new BinaryOpNode(left, op, right), start);
        }
        return left;
    }

    private AstNode parseConcatenation() {
        int start = currentPosition();
        AstNode left = parseAddition();
        while (check(TokenType.AMPERSAND)) {
            advance();
            AstNode right = parseAddition();
            left = withRange(new BinaryOpNode(left, Operator.CONCAT, right), start);
        }
        return left;
    }

    private AstNode parseAddition() {
        int start = currentPosition();
        AstNode left = parseMultiplication();
        while (isAddOp()) {
            Operator op = peek().getValue().equals("+") ? Operator.PLUS : Operator.MINUS;
            advance();
            AstNode right = parseMultiplication();
            left = withRange(new BinaryOpNode(left, op, right), start);
        }
        return left;
    }

    private AstNode parseMultiplication() {
        int start = currentPosition();
        AstNode left = parsePower();
        while (isMulOp()) {
            Operator op = peek().getValue().equals("*") ? Operator.MULTIPLY : Operator.DIVIDE;
            advance();
            AstNode right = parsePower();
            left = withRange(new BinaryOpNode(left, op, right), start);
        }
        return left;
    }

    private AstNode parsePower() {
        int start = currentPosition();
        AstNode left = parseUnary();
        while (check(TokenType.CARET)) {
            advance();
            AstNode right = parseUnary();
            left = withRange(new BinaryOpNode(left, Operator.POWER, right), start);
        }
        return left;
    }

    private AstNode parseUnary() {
        int start = currentPosition();
        if (check(TokenType.OPERATOR)) {
            String op = peek().getValue();
            if (op.equals("-")) {
                advance();
                AstNode operand = parseUnary();
                return withRange(new UnaryOpNode(UnaryOpNode.UnaryOperator.NEGATE, operand), start);
            } else if (op.equals("+")) {
                advance();
                AstNode operand = parseUnary();
                return withRange(new UnaryOpNode(UnaryOpNode.UnaryOperator.PLUS, operand), start);
            }
        }
        return parsePostfix();
    }

    private AstNode parsePostfix() {
        int start = currentPosition();
        AstNode node = parsePrimary();
        if (check(TokenType.PERCENT)) {
            advance();
            node = withRange(new UnaryOpNode(UnaryOpNode.UnaryOperator.PERCENT, node), start);
        }
        return node;
    }

    private AstNode parsePrimary() {
        int start = currentPosition();
        Token token = peek();

        switch (token.getType()) {
            case NUMBER -> {
                advance();
                return withRange(new LiteralNode(Double.parseDouble(token.getValue())), start);
            }
            case STRING -> {
                advance();
                return withRange(new LiteralNode(token.getValue()), start);
            }
            case BOOLEAN -> {
                advance();
                return withRange(new LiteralNode(token.getValue().equals("TRUE")), start);
            }
            case ERROR_LITERAL -> {
                advance();
                return withRange(new LiteralNode(token.getValue(), LiteralNode.LiteralType.ERROR), start);
            }
            case OPEN_PAREN -> {
                advance();
                AstNode expr = parseExpression();
                expect(TokenType.CLOSE_PAREN);
                return expr;
            }
            case OPEN_BRACE -> {
                return parseArrayLiteral();
            }
            case WORKBOOK_REF -> {
                return parseExternalRef();
            }
            case FUNCTION_NAME -> {
                return parseFunctionCall();
            }
            case CELL_REF -> {
                return parseCellRefOrRange();
            }
            case IDENTIFIER -> {
                return parseIdentifierRef();
            }
            default -> throw new ParserException(
                    "expression", token.getType().name(), token.getPosition());
        }
    }

    private AstNode parseFunctionCall() {
        int start = currentPosition();
        Token nameToken = advance();
        String name = nameToken.getValue();

        expect(TokenType.OPEN_PAREN);

        // Special handling for LAMBDA
        if (name.equals("LAMBDA")) {
            return parseLambdaBody(start);
        }
        // Special handling for LET
        if (name.equals("LET")) {
            return parseLetBody(start);
        }

        List<AstNode> args = new ArrayList<>();
        if (!check(TokenType.CLOSE_PAREN)) {
            args.add(parseExpression());
            while (check(TokenType.COMMA)) {
                advance();
                args.add(parseExpression());
            }
        }
        expect(TokenType.CLOSE_PAREN);
        return withRange(new FunctionCallNode(name, args), start);
    }

    private AstNode parseLambdaBody(int start) {
        List<String> params = new ArrayList<>();
        // Read parameters until we find the body (last argument)
        List<AstNode> allArgs = new ArrayList<>();
        allArgs.add(parseExpression());
        while (check(TokenType.COMMA)) {
            advance();
            allArgs.add(parseExpression());
        }
        expect(TokenType.CLOSE_PAREN);

        // Last arg is the body, rest are parameter names
        AstNode body = allArgs.get(allArgs.size() - 1);
        for (int i = 0; i < allArgs.size() - 1; i++) {
            AstNode paramNode = allArgs.get(i);
            if (paramNode instanceof NameRefNode nameRef) {
                params.add(nameRef.getName());
            } else if (paramNode instanceof CellRefNode cellRef) {
                params.add(cellRef.toFormulaString());
            } else {
                params.add(paramNode.toFormulaString());
            }
        }
        return withRange(new LambdaNode(params, body), start);
    }

    private AstNode parseLetBody(int start) {
        List<Map.Entry<String, AstNode>> bindings = new ArrayList<>();
        List<AstNode> allArgs = new ArrayList<>();
        allArgs.add(parseExpression());
        while (check(TokenType.COMMA)) {
            advance();
            allArgs.add(parseExpression());
        }
        expect(TokenType.CLOSE_PAREN);

        // Pattern: name1, value1, name2, value2, ..., body
        AstNode body = allArgs.get(allArgs.size() - 1);
        for (int i = 0; i < allArgs.size() - 1; i += 2) {
            String name;
            AstNode nameNode = allArgs.get(i);
            if (nameNode instanceof NameRefNode nameRef) {
                name = nameRef.getName();
            } else {
                name = nameNode.toFormulaString();
            }
            AstNode value = (i + 1 < allArgs.size() - 1) ? allArgs.get(i + 1) : body;
            bindings.add(LetNode.binding(name, value));
        }
        return withRange(new LetNode(bindings, body), start);
    }

    private AstNode parseCellRefOrRange() {
        int start = currentPosition();
        CellRefNode cellRef = parseSingleCellRef();

        // Check for range operator ':'
        if (check(TokenType.COLON)) {
            advance();
            CellRefNode endRef = parseSingleCellRef();
            return withRange(new RangeNode(cellRef, endRef), start);
        }
        return cellRef;
    }

    private CellRefNode parseSingleCellRef() {
        int start = currentPosition();
        Token token = expect(TokenType.CELL_REF);
        String ref = token.getValue();
        return withRange(parseCellRefString(ref), start);
    }

    private CellRefNode parseCellRefString(String ref) {
        int i = 0;
        boolean colAbsolute = false;
        boolean rowAbsolute = false;

        if (i < ref.length() && ref.charAt(i) == '$') { colAbsolute = true; i++; }
        StringBuilder col = new StringBuilder();
        while (i < ref.length() && Character.isLetter(ref.charAt(i))) { col.append(ref.charAt(i)); i++; }
        if (i < ref.length() && ref.charAt(i) == '$') { rowAbsolute = true; i++; }
        int row = Integer.parseInt(ref.substring(i));

        return new CellRefNode(col.toString().toUpperCase(), row, colAbsolute, rowAbsolute);
    }

    private AstNode parseIdentifierRef() {
        int start = currentPosition();
        Token token = advance();
        String name = token.getValue();

        // Check if followed by '!' (sheet reference)
        if (check(TokenType.EXCLAIM)) {
            advance();
            AstNode ref = parsePrimary();
            return withRange(new SheetRefNode(name, ref), start);
        }

        return withRange(new NameRefNode(name), start);
    }

    private AstNode parseExternalRef() {
        int start = currentPosition();
        Token wbToken = advance(); // WORKBOOK_REF token containing the workbook name
        String workbookName = wbToken.getValue();

        // Expect sheet name (IDENTIFIER or quoted) followed by '!'
        String sheetName;
        if (check(TokenType.IDENTIFIER)) {
            sheetName = advance().getValue();
        } else if (check(TokenType.CELL_REF)) {
            // Sometimes the sheet+cell parses oddly; treat as sheet name
            sheetName = advance().getValue();
            // If no '!' follows, this was actually the cell ref within the sheet
            if (!check(TokenType.EXCLAIM)) {
                CellRefNode cellRef = parseCellRefString(sheetName);
                ExternalRefNode node = new ExternalRefNode(workbookName, "", cellRef);
                node.setResolved(false);
                node.setUnresolvedReason("Cannot resolve external workbook '" + workbookName
                        + "'. Ensure the file is in the same directory.");
                return withRange(node, start);
            }
        } else {
            // Cannot parse sheet name — mark as unresolved
            AstNode placeholder = new ErrorNode("Unparseable external reference", "[" + workbookName + "]...");
            ExternalRefNode node = new ExternalRefNode(workbookName, "", placeholder);
            node.setResolved(false);
            node.setUnresolvedReason("Failed to parse external reference to workbook '" + workbookName
                    + "'. Ensure the referenced file is in the same directory and accessible.");
            return withRange(node, start);
        }

        // Consume '!'
        if (check(TokenType.EXCLAIM)) {
            advance();
        }

        // Parse the inner cell/range reference
        AstNode innerRef;
        if (check(TokenType.CELL_REF)) {
            innerRef = parseCellRefOrRange();
        } else {
            innerRef = parsePrimary();
        }

        ExternalRefNode node = new ExternalRefNode(workbookName, sheetName, innerRef);
        node.setResolved(false);
        node.setUnresolvedReason("External workbook '" + workbookName
                + "' is not loaded. Ensure the file is in the same directory and upload it for full resolution.");
        return withRange(node, start);
    }

    private AstNode parseArrayLiteral() {
        int start = currentPosition();
        expect(TokenType.OPEN_BRACE);
        List<List<AstNode>> rows = new ArrayList<>();
        List<AstNode> currentRow = new ArrayList<>();
        currentRow.add(parseExpression());

        while (!check(TokenType.CLOSE_BRACE) && !check(TokenType.EOF)) {
            if (check(TokenType.COMMA)) {
                advance();
                currentRow.add(parseExpression());
            } else if (check(TokenType.SEMICOLON)) {
                advance();
                rows.add(currentRow);
                currentRow = new ArrayList<>();
                currentRow.add(parseExpression());
            } else {
                break;
            }
        }
        rows.add(currentRow);
        expect(TokenType.CLOSE_BRACE);
        return withRange(new ArrayLiteralNode(rows), start);
    }

    // Helper methods
    private Token peek() { return tokens.get(pos); }
    private Token advance() { return tokens.get(pos++); }
    private int currentPosition() { return peek().getPosition(); }

    private boolean check(TokenType type) {
        return peek().getType() == type;
    }

    private Token expect(TokenType type) {
        Token token = peek();
        if (token.getType() != type) {
            throw new ParserException(type.name(), token.getType().name(), token.getPosition());
        }
        return advance();
    }

    private boolean isComparisonOp() {
        if (!check(TokenType.OPERATOR)) return false;
        String v = peek().getValue();
        return v.equals("=") || v.equals("<>") || v.equals("<") || v.equals(">") || v.equals("<=") || v.equals(">=");
    }

    private Operator readComparisonOp() {
        Token t = advance();
        return switch (t.getValue()) {
            case "=" -> Operator.EQ;
            case "<>" -> Operator.NE;
            case "<" -> Operator.LT;
            case ">" -> Operator.GT;
            case "<=" -> Operator.LE;
            case ">=" -> Operator.GE;
            default -> throw new ParserException("comparison operator", t.getValue(), t.getPosition());
        };
    }

    private boolean isAddOp() {
        if (!check(TokenType.OPERATOR)) return false;
        String v = peek().getValue();
        return v.equals("+") || v.equals("-");
    }

    private boolean isMulOp() {
        if (!check(TokenType.OPERATOR)) return false;
        String v = peek().getValue();
        return v.equals("*") || v.equals("/");
    }

    private <T extends AstNode> T withRange(T node, int start) {
        node.setSourceRange(new SourceRange(start, currentPosition()));
        return node;
    }
}
