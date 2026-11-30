package tokenizer;

/* 
This is supposed to convert any expression into tokens so like we have "x = 2" for instance so we tokenize this into
[NAME(x)@0, EQ@2, NUM(2)]

So a Token has: 
1. Kind of token it is
2. String text showing WHAT is in the token
3. Position
Whitespaces are ignored
*/
public record Token(TokenKind kind, String text, int pos) {
    /*
    Broadly we have 2 type of tokens:
        1. Which have text worth storing (NUM(2.5), NAME(x), CMD(ddot))
        2. Which is just a Token type with no exact input to store
    */
   @Override 
   public String toString() {
        if (kind == TokenKind.NUM || kind == TokenKind.NAME || kind == TokenKind.CMD) return kind + "(" + text + ")@" + pos;
        else return kind + "@" + pos;
   }
}
