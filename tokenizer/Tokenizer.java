package tokenizer;
import java.util.*;

import exceptions.parsingExceptions.*;

public class Tokenizer {
    // Things allowed after a backshlash
    public static final Set<String> functions = Set.of("sin", "cos", "tan", "exp", "ln", "sqrt","sec", "csc", "cot", "arcsin",
                                                "arccos", "arctan", "sinh", "cosh", "tanh", "log");
    public static final Set<String> greekAlphabet = Set.of(
        "alpha", "beta", "gamma", "delta", "epsilon", "zeta", "eta", "theta", "iota", "kappa",
        "lambda", "mu", "nu", "xi", "rho", "sigma", "tau", "phi", "chi", "psi", "omega",
        "Gamma", "Delta", "Theta", "Lambda", "Xi", "Sigma", "Phi", "Psi", "Omega");
    static final Set<String> misc = Set.of("frac", "dot", "ddot", "pi", "e");
    static final Set<String> spacing = Set.of("quad", "qquad");

    public static List<Token> tokenize(String input) 
    throws UnexpectedCharacterException, 
           MalformedNumberException,
           DanglingBackslashException,
           InvalidCommandException
    {
        List<Token> tokens = new ArrayList<>();
        int pos = 0;
        while (pos < input.length()) {
            char c = input.charAt(pos);
            // Ignore whitespace
            if (c == ' ') pos++;

            // Dealing with numbers (Sadly in LaTeX '.5' is valid)
            else if (Character.isDigit(c) || (c == '.' && pos+1 < input.length() && Character.isDigit(input.charAt(pos+1)))) {
                // We need to make sure there is only 1 decimal point in a number
                int dotCount = 0;
                if (c == '.') dotCount = 1;
                // If token is of kind NUM
                TokenKind kind = TokenKind.NUM;
                // We also store the starting position for the Token construction
                int position = pos+1;
                // We initialise a String builder to hold the whole number
                StringBuilder number = new StringBuilder();
                // Since we know the current char is a digit we append it
                number.append(c);
                // Now we run a loop checking if the next number is a digit/'.' or not
                while (pos+1 < input.length()) {
                    // We move to the next position
                    pos++;
                    // We update value of c (since the previous char is already dealt with) 
                    c = input.charAt(pos);
                    // We update the dot count
                    if (c == '.') dotCount++;
                    // If it is a digit/'.' we append it to the StringBuilder
                    if (dotCount > 1) throw new MalformedNumberException(pos+1);
                    if(dotCount <=1 && (Character.isDigit(c) || c == '.')) {
                        number.append(c);
                    }
                    // If it is not valid then we go back to the previous one and start from there
                    // We will be doing a pos++ in the end as the "DONE now move on" typa thing after this so it cancels
                    // out but doesn't matter
                    else {
                        pos--;
                        break;
                    }
                }

                String num = number.toString();
                Token token = new Token(kind, num, position);
                tokens.add(token);
                pos++;
            }

            // Dealing with Backslash commands
            else if (c == '\\') {
                TokenKind kind = TokenKind.CMD;
                int position = pos+1;
                StringBuilder command = new StringBuilder();

                // We check if the backslash actually initiates a command or not
                // So first we check the immediate next one and then run the loop
                if (pos+1 >= input.length()) throw new DanglingBackslashException(pos+1);
                
                pos++;
                c = input.charAt(pos);
                if (c == ',' || c == ';' || c == ':' || c == '!' || c == ' ') {
                    pos++;
                    continue;
                }
                else if (Character.isLetter(c)) {
                    command.append(c);
                    while(pos+1 < input.length()) {
                        pos++;
                        c = input.charAt(pos);
                        if (Character.isLetter(c)) command.append(c);
                        else { pos--; break; }
                    }
                }
                else {
                    throw new UnexpectedCharacterException(pos+1, c);
                }

                // Command has been written using similar logic as the Number loop, now we must check if the command
                // is a valid command at all or not. So it is valid if it is in one of those sets, also it is just spacing
                // if it is quad or qquad
                String cmd = command.toString();
                Token token = null;
                if (functions.contains(cmd) || misc.contains(cmd)) {
                    StringBuilder name = new StringBuilder(cmd);
                    token = new Token(kind, name.toString(), position);
                }

                else if (greekAlphabet.contains(cmd)) {
                    StringBuilder name = new StringBuilder(cmd);
                    kind = TokenKind.NAME;
                    
                    if (pos+1 < input.length() && input.charAt(pos+1) == '_') {
                        pos = TokenizerHelper.readSubscript(input, pos+1, name);
                        if (pos+1 < input.length() && input.charAt(pos+1) == '\'') {
                            while(pos+1 < input.length()) {
                                if (input.charAt(pos+1) == '\'') {
                                    name.append('\'');
                                    pos++;
                                }
                                else {
                                    break;
                                }
                            }
                        }
                    }

                    else if (pos+1 < input.length() && input.charAt(pos+1) == '\'') {
                        while(pos+1 < input.length()) {
                            if (input.charAt(pos+1) == '\'') {
                                name.append('\'');
                                pos++;
                            }
                            else {
                                break;
                            }
                        }
                    }

                    token = new Token(kind, name.toString(), position);
                }
                else if (spacing.contains(cmd)) pos++;
                else if (cmd.equals("cdot") || cmd.equals("times")) token = new Token(TokenKind.STAR, "*", position);
             
                // /dot, /ddot, /frac are handled in the Parser due to positional inaccuracy in syntax
                else if (cmd.equals("left") && pos+1 < input.length() && input.charAt(pos+1) == '(') {
                    token = new Token(TokenKind.LPAREN, "(", position);
                    pos++;
                }
                else if (cmd.equals("right") && pos+1 < input.length() && input.charAt(pos+1) == ')') {
                    token = new Token(TokenKind.RPAREN, ")", position);
                    pos++;
                }
                else throw new InvalidCommandException(position,cmd);

                if (token != null && (!cmd.equals("dot") || !cmd.equals("ddot"))) {
                    tokens.add(token);
                    pos++;
                }
            }

            // Dealing with names
            // So a var name is always only a single character, also duplicate chars don't matter you can obviously
            // Use one variable multiple times. so xy -> Name(x)@1 Name(y)@2 NOT Name(xy)@1
            // Another thing, check for subscript, i.e if the letter is followed by a '_' then deal w subscript
            else if (Character.isLetter(c)) {
                TokenKind kind = TokenKind.NAME;
                int position = pos+1;
                StringBuilder variable = new StringBuilder();
                variable.append(c);

                // Peek (don't move yet): is there a '_' right after the letter?
                if (pos+1 < input.length() && input.charAt(pos+1) == '_') {
                    // readSubscript leaves pos on the LAST char of the subscript
                    pos = TokenizerHelper.readSubscript(input, pos+1, variable);

                    if (pos+1 < input.length() && input.charAt(pos+1) == '\'') {
                            while(pos+1 < input.length()) {
                                if (input.charAt(pos+1) == '\'') {
                                    variable.append('\'');
                                    pos++;
                                }
                                else {
                                    break;
                                }
                            }
                        }
                }

                else if (pos+1 < input.length() && input.charAt(pos+1) == '\'') {
                    while(pos+1 < input.length()) {
                        if (input.charAt(pos+1) == '\'') {
                            variable.append('\'');
                            pos++;
                        }
                        else {
                            break;
                        }
                    }
                }

                Token token = new Token(kind, variable.toString(), position);
                tokens.add(token);
                pos++;
            }

            // Dealing with other unary inputs
            else {
                Token token;
                if (c == '\'') token = new Token(TokenKind.PRIME, "\'", pos+1);      
                else if (c == '+') token = new Token(TokenKind.PLUS, "+", pos+1); 
                else if (c == '-') token = new Token(TokenKind.MINUS, "-", pos+1); 
                else if (c == '*') token = new Token(TokenKind.STAR, "*", pos+1); 
                else if (c == '/') token = new Token(TokenKind.SLASH, "/", pos+1); 
                else if (c == '^') token = new Token(TokenKind.CARET, "^", pos+1); 
                else if (c == '(') token = new Token(TokenKind.LPAREN, "(", pos+1); 
                else if (c == ')') token = new Token(TokenKind.RPAREN, ")", pos+1);
                else if (c == '{') token = new Token(TokenKind.LBRACE, "{", pos+1);  
                else if (c == '}') token = new Token(TokenKind.RBRACE, "}", pos+1); 
                else if (c == '=') token = new Token(TokenKind.EQ, "=", pos+1); 
                else throw new UnexpectedCharacterException(pos+1,c);
                tokens.add(token);
                pos++;
            }
        }

        tokens.add(new Token(TokenKind.END, "", input.length()+1));
        return tokens;
    }
}
