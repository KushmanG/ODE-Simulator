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
            else if (token.kind() == TokenKind.CMD && token.text().equals("pi")) return new Num("pi", Math.PI);
            else if (token.kind() == TokenKind.CMD && token.text().equals("e")) return new Num("e", Math.E);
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

        if ((tokens.get(lo).kind().equals(TokenKind.LBRACE) && hi == Helper.findMatchingClosure(lo,hi,true,tokens) || 
             tokens.get(lo).kind().equals(TokenKind.LPAREN) && hi == Helper.findMatchingClosure(lo,hi,false,tokens))) {
                if (lo + 1 > hi - 1) throw new ParseException(tokens.get(lo).pos(), "Empty Brackets");
                return build(lo+1,hi-1);
            }

        
        if (tokens.get(lo).kind().equals(TokenKind.CMD)) {
            Token token = tokens.get(lo);
            String funcName = token.text();

            Node parent = null;

            // We treat x', x'' and higher derivatives as a separate variable so we js append ' or '' to the var name
            /*
                We may have 2 typa things:
                    1. /dot{x} i.e [CMD(dot)@lo, LBRACE@lo+1, Var(x)@lo+2] -> x' i.e ' added to token @ lo+2
                    2. /dot x  i.e [CMD(dot)@lo, Var(x)@lo+1] -> x' i.e ' added to token @ lo+1
            */
            if (funcName.equals("dot")) {
                if (tokens.get(lo+1).text().equals("{") && tokens.get(lo+2).kind().equals(TokenKind.NAME) && tokens.get(lo+3).text().equals("}")) {
                    StringBuilder var = new StringBuilder(tokens.get(lo+2).text());
                    if (tokens.get(lo+4).text().equals("'")) {
                        int pos = lo+4;
                        while(tokens.get(pos).text().equals("'")) {
                            if (tokens.get(pos).text().equals("'")) {
                                    var.append('\'');
                                    pos++;
                                }
                                else {
                                    break;
                                }
                        }
                    }
                    return new Var(var + "\'");
                }
                else if (tokens.get(lo+1).kind().equals(TokenKind.NAME)) {
                    return new Var(tokens.get(lo+1).text() + "\'");
                }
            }

            else if (funcName.equals("ddot")) {
                if (tokens.get(lo+1).text().equals("{") && tokens.get(lo+2).kind().equals(TokenKind.NAME) && tokens.get(lo+3).text().equals("}")) {
                    StringBuilder var = new StringBuilder(tokens.get(lo+2).text());
                    if (tokens.get(lo+4).text().equals("'")) {
                        int pos = lo+4;
                        while(tokens.get(pos).text().equals("'")) {
                            if (tokens.get(pos).text().equals("'")) {
                                    var.append('\'');
                                    pos++;
                                }
                                else {
                                    break;
                                }
                        }
                    }
                    return new Var(var + "\'\'");
                }
                else if (tokens.get(lo+1).kind().equals(TokenKind.NAME)) return new Var(tokens.get(lo+1).text() + "\'\'");
                else throw new ParseException(tokens.get(lo).pos(), "Can't evaluate derivatives to expressions, please make sure to write single variable derivatives only -> x' ✅ .. {x+y}' ❌");
            }

            else if (funcName.equals("frac")) {
                int c1 = -1;
                int c2 = -1;
                // \frac{A}{B}: two brace groups, the second one must end exactly at hi
                if (lo+1 <= hi && tokens.get(lo+1).text().equals("{")) c1 = Helper.findMatchingClosure(lo+1, hi, true, tokens);
                if (c1 != -1 && c1+1 <= hi && tokens.get(c1+1).text().equals("{")) c2 = Helper.findMatchingClosure(c1+1, hi, true, tokens);
                if (c2 != hi) throw new ParseException(tokens.get(lo).pos(), "\\frac needs {numerator}{denominator}");

                // Both braces included so the bracket level strips them (and catches empty ones)
                Node leftChild = build(lo+1,c1);
                Node rightChild = build(c1+1,c2);
                parent = new BinOp(leftChild, "/", rightChild);

                // goodnight 
            }

            else if (Tokenizer.functions.contains(funcName)) {
                Node child = build(lo+1, hi);
                parent = new Func(funcName, child);
            }

            else throw new ParseException(lo, "Unexpected \\" + tokens.get(lo).text());

            if (parent != null) return parent;
        }

        // If nothing happens
        throw new ParseException(tokens.get(lo).pos(), "Not handled yet");
    }
    
    public Node parse() throws ParseException { 
        // Depth check, net depth must be 0, negative depth not allowed
        /*
            This depth check allows us to freely:
                1. Assume that every bracket is closed
                2. Assume that every bracket is closed by a bracket of its own kind
            
            So we use two stacks of Left Brackets (LPAREN/LBRACE) and pop the stack as soon as we get a Right Bracket, if we find a Right Bracket
            and the stack is empty then we throw an error
        */
       if (tokens.size() > 1000) throw new ParseException(0, "Expressions with more than 1000 tokens are not permitted (OR needed as per usual LaTeX expressions) by current parsing algorithm");
       Stack<Token> paren = new Stack<>();
       Stack<Token> brace = new Stack<>();
       for (int i = 0; i < tokens.size(); i++) {
            Token token = tokens.get(i);
            TokenKind kind = token.kind();

            if (kind.equals(TokenKind.LPAREN)) paren.add(token);
            else if (kind.equals(TokenKind.LBRACE)) brace.add(token);

            else if (kind.equals(TokenKind.RPAREN)) {
                if (paren.isEmpty()) throw new ParseException(token.pos(), "Unexpected bracket closure ')'");
                // A '{' opened after the latest '(' is still open -> crossed, like ({)}
                if (!brace.isEmpty() && brace.peek().pos() > paren.peek().pos()) throw new ParseException(token.pos(), "Crossed brackets: '{' must be closed before ')'");
                paren.pop();
            }

            else if (kind.equals(TokenKind.RBRACE)) {
                if (brace.isEmpty()) throw new ParseException(token.pos(), "Unexpected bracket closure '}'");
                // A '(' opened after the latest '{' is still open -> crossed, like {(})
                if (!paren.isEmpty() && paren.peek().pos() > brace.peek().pos()) throw new ParseException(token.pos(), "Crossed brackets: '(' must be closed before '}'");
                brace.pop();
            }
       }

       if (paren.size() + brace.size() > 0) {
            String listOfPositionsP = "";
            for (int i = 0; i < paren.size(); i++) {
                Token token = paren.get(i);
                listOfPositionsP += token.pos() + " ";
            }

            String listOfPositionsB = "";
            for (int i = 0; i < brace.size(); i++) {
                Token token = brace.get(i);
                listOfPositionsB += token.pos() + " ";
            }

            if (paren.size() > 0 && brace.size() == 0) throw new UnclosedBracketException(paren.get(0).pos(), "Parantheses at positions: " + listOfPositionsP + "are not closed"); // no space in "are not closed" cz listOfPositions leaves a trailing whitespace anyway
            else if (paren.size() == 0 && brace.size() > 0) throw new UnclosedBracketException(brace.get(0).pos(), "Braces at positions: " + listOfPositionsB + "are not closed"); 
            else throw new UnclosedBracketException(Math.min(paren.get(0).pos(),brace.get(0).pos()), "Braces at positions " + listOfPositionsB + "and Parantheses at positions " + listOfPositionsP + "are not closed"); 
        }
        
        // Return tree
        return build(0, tokens.size() - 2); 
    }
}
