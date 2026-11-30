package parser;
import java.util.*;
import tokenizer.*;
import expressions.*;
import exceptions.parsingExceptions.*;

// It takes the list of tokens and returns a tree built as per mathematical precedence rules
public class Parser {
    private final List<Token> tokens;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    // We make a recursive function that iterates through the List of Tokens and chooses the token with LOWEST precedence
    // and highest associativity and makes it the root node, then moves to the next leaf node and assigns it the next value
    // Recursively (sorry for poor explanation im flowin rn)
    private Node build(int lo, int hi) throws ParseException {
        if (lo > hi) throw new InvalidLimitsException(tokens.get(lo).pos());
        // Base Case for recursion
        if (lo == hi) {
            // If it is a NUM/VAR then we store it as the leaf node otherwise throw Exception
            Token token = tokens.get(hi);
            if (token.kind() == TokenKind.NUM) return new Num(token.text(), Double.parseDouble(token.text()));
            else if (token.kind() == TokenKind.NAME) return new Var(token.text());
            else throw new ParseException(token.pos(), "Expression Tree's leaf node must be an operand (number/variable)");
        }

        // Now we check for the char with lowest precedence and highest associativity (i.e leftmost in RL and rightmost in LR)
        // Using a Kadane-type algorithm (Kushman's algorithm xD, definitely not)
        /*
            Order in the tree, top to bottom:
                1. Add/Substract                [TokenKind: PLUS/MINUS] -> Rightmost 
                2. Multiply/Divide              [TokenKind: STAR/SLASH or CMD(\cdot or \times)] -> Rightmost
                3. Implicit Multiplication      [If 2 vars are written side by side -> Multiplication]
                4. Unary Minus ('-' at lo)      [TokenKind: MINUS at lo] -> N/A
                5. Power                        [TokenKind: CARET] -> Leftmost
                6. Brackets                     [TokenKind: L/R BRACE or PAREN] -> N/A
                7. Commands                     [TokenKind: CMD] -> N/A
                8. Number/Variable              [TokenKind: NUM/NAME] -> N/A
        */

        int splitAt = Helper.findAddSub(lo, hi, tokens);
        if (splitAt != -1) {
            Node leftChild = build(lo, splitAt-1);
            Node rightChild = build(splitAt+1,hi);
            Node parent = new BinOp(leftChild, tokens.get(splitAt).text(), rightChild);
            return parent;
        }

        splitAt = Helper.findMulDiv(lo, hi, tokens);
        if (splitAt != -1) {
            Node leftChild = build(lo, splitAt-1);
            Node rightChild = build(splitAt+1,hi);
            Node parent = new BinOp(leftChild, tokens.get(splitAt).text(), rightChild);
            return parent;
        }

        splitAt = Helper.findImplicitMul(lo, hi, tokens);
        if (splitAt != -1) {
            Node leftChild = build(lo,splitAt);
            Node rightChild = build(splitAt+1,hi);
            Node parent = new BinOp(leftChild, "*", rightChild);
            return parent;
        }

        splitAt = Helper.findUnaryMinus(lo, hi, tokens);
        if (splitAt != -1) {
            Node rightChild = build(splitAt+1, hi);
            Node parent = new Func("neg", rightChild);
            return parent;
        }

        splitAt = Helper.findCaret(lo, hi, tokens);
        if (splitAt != -1) {
            Node leftChild = build(lo, splitAt-1);
            Node rightChild = build(splitAt+1,hi);
            Node parent = new BinOp(leftChild, tokens.get(splitAt).text(), rightChild);
            return parent;
        }

        // If nothing happens
        throw new ParseException(tokens.get(lo).pos(), "Not handled yet");
    }
    
    public Node parse() throws ParseException { return build(0, tokens.size() - 2); }
}
