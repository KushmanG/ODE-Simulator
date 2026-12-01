package parser;
import java.util.*;
import tokenizer.*;
import exceptions.parsingExceptions.ParseException;

public class Helper {
    // True if the token is a binary operator (+ - * / ^ \cdot \times) [This is a helper function for the helper class]
    private static boolean isOperator(Token token) {
        TokenKind kind = token.kind();
        if (kind.equals(TokenKind.PLUS) || kind.equals(TokenKind.MINUS) || kind.equals(TokenKind.STAR)
            || kind.equals(TokenKind.SLASH) || kind.equals(TokenKind.CARET)) return true;
        else return false;
    }

    // All the find functions return the position to split the List at
    // If splitAt == -1 then we continue to the next function
    public static int findAddSub(int lo, int hi, List<Token> tokens) throws ParseException {
        int splitAt = -1;
        // Depth = Number of parantheses we are in, only ADD/SUB outside ALL parantheses shall be counted here
        // So we split iff depth == 0;
        int depth = 0;
        for (int i = lo; i <= hi; i++) {
            TokenKind kind = tokens.get(i).kind();

            // Only split if depth == 0
            if (kind.equals(TokenKind.LBRACE) || kind.equals(TokenKind.LPAREN)) depth++;
            else if (kind.equals(TokenKind.RBRACE) || kind.equals(TokenKind.RPAREN)) depth--;

            if (kind.equals(TokenKind.PLUS) && depth == 0) splitAt = i;
            else if (kind.equals(TokenKind.MINUS) && i != lo && !isOperator(tokens.get(i-1)) && depth == 0) splitAt = i;        
        }

        if (splitAt == lo) throw new ParseException(tokens.get(splitAt).pos(), "Missing expression before '" + tokens.get(splitAt).text() +"'");
        else if (splitAt == hi) throw new ParseException(tokens.get(splitAt).pos(), "Missing expression after '" + tokens.get(splitAt).text() +"'");

        return splitAt;
    }

    public static int findMulDiv(int lo, int hi, List<Token> tokens) throws ParseException {
        int splitAt = -1;
        int depth = 0;
        for (int i = lo; i <= hi; i++) {
            Token token = tokens.get(i);
            TokenKind kind = token.kind();

            if (kind.equals(TokenKind.LBRACE) || kind.equals(TokenKind.LPAREN)) depth++;
            else if (kind.equals(TokenKind.RBRACE) || kind.equals(TokenKind.RPAREN)) depth--;

            if ((kind.equals(TokenKind.STAR) || kind.equals(TokenKind.SLASH)) && depth == 0) splitAt = i;
        }

        if (splitAt == lo) throw new ParseException(tokens.get(splitAt).pos(), "Missing expression before '" + tokens.get(splitAt).text() +"'");
        if (splitAt == hi) throw new ParseException(tokens.get(splitAt).pos(), "Missing expression after '" + tokens.get(splitAt).text() +"'");
        return splitAt;
    }

    // Implicit multiplication may start with NUM NAME PRIME RPAREN RBRACE, a Greek CMD 
    // And it may end with NAME LPAREN, any CMD
    

    // Make 2 helpers to check if the start peice is one of those and end peice is one of those
    private static boolean validStartToken(Token token) {
        TokenKind kind = token.kind();
        if (kind.equals(TokenKind.NUM) || kind.equals(TokenKind.NAME) || kind.equals(TokenKind.PRIME) ||
            kind.equals(TokenKind.RPAREN) || kind.equals(TokenKind.RBRACE) || ((kind.equals(TokenKind.CMD) && Tokenizer.greekAlphabet.contains(token.text().split("_")[0])) || token.text().equals("pi"))) {
                return true;
            }
        else return false;

        // Up there we did token.text().split("_")[0] cz omega_0 is valid but it is not in the set so it won't be counted but it shd be
        // SO we try to ignore the subscript
    }

    private static boolean validEndToken(Token token) {
        TokenKind kind = token.kind();
        if (kind.equals(TokenKind.NAME) || kind.equals(TokenKind.LPAREN) || kind.equals(TokenKind.CMD)) return true;
        else return false;
    }

    public static int findImplicitMul(int lo, int hi, List<Token> tokens) {
        int splitAt = -1;
        int depth = 0;
        for (int i = lo; i < hi; i++) {
            Token token = tokens.get(i);
            Token nextToken = tokens.get(i+1);
            TokenKind kind = token.kind();

            if (kind.equals(TokenKind.LBRACE) || kind.equals(TokenKind.LPAREN)) depth++;
            else if (kind.equals(TokenKind.RBRACE) || kind.equals(TokenKind.RPAREN)) depth--;

            if (validStartToken(token) && validEndToken(nextToken) && depth == 0) splitAt = i;
        }

        // Here splitAt == lo is valid and splitAt == hi is not possible so 
        return splitAt;
    }

    public static int findUnaryMinus(int lo, int hi, List<Token> tokens) {
        int splitAt = -1;
        if (tokens.get(lo).kind().equals(TokenKind.MINUS)) splitAt = lo;
        return splitAt;
    }

    public static int findCaret(int lo, int hi, List<Token> tokens) {
        int splitAt = -1;
        int depth = 0;
        for (int i = lo; i <= hi; i++) {
            TokenKind kind = tokens.get(i).kind();

            // Only split if depth == 0
            if (kind.equals(TokenKind.LBRACE) || kind.equals(TokenKind.LPAREN)) depth++;
            else if (kind.equals(TokenKind.RBRACE) || kind.equals(TokenKind.RPAREN)) depth--;

            if (kind.equals(TokenKind.CARET) && depth == 0) {
                splitAt = i;
                break;
            }
        }

        if (splitAt == lo) throw new ParseException(tokens.get(splitAt).pos(), "Missing expression before '" + tokens.get(splitAt).text() +"'");
        else if (splitAt == hi) throw new ParseException(tokens.get(splitAt).pos(), "Missing expression after '" + tokens.get(splitAt).text() +"'");

        return splitAt;

    }

    public static int findMatchingClosure(int start, int hi, boolean isBrace, List<Token> tokens) {
        // Since we already performed depth check in the parser the case of there being no closure to a brace is not possible in the recursive stage
        // But still depth shd be 0
        int depth = 0;
        for (int j = start;  j <= hi; j++) {
            Token token = tokens.get(j);
            TokenKind kind = token.kind();

            if (kind.equals(TokenKind.LBRACE) || kind.equals(TokenKind.LPAREN)) depth++;
            else if (kind.equals(TokenKind.RBRACE) || kind.equals(TokenKind.RPAREN)) depth--;

            if (isBrace && kind.equals(TokenKind.RBRACE) && depth == 0) return j;
            else if (!isBrace && kind.equals(TokenKind.RPAREN) && depth == 0) return j;
        }
        return -1; // For namesake tbh
    }

}
