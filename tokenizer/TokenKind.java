package tokenizer;

// Every kind of "word" the lexer can produce
public enum TokenKind {
    NUM,      // a number: 2, 9.81, .5, 
    NAME,     // a one-letter name:   x, g, L, x_1, k_12
    CMD,      // a backslash command: \sin \cos \tan \exp \ln \sqrt, \frac, \dot, \ddot, \pi,
              // and Greek letters (\theta, \omega_0, ...), stored without the backslash
    PRIME,    // '
    PLUS,     // +
    MINUS,    // -
    STAR,     // *   (also \cdot and \times)
    SLASH,    // /
    CARET,    // ^
    LPAREN,   // (   (also \left( )
    RPAREN,   // )   (also \right) )
    LBRACE,   // {
    RBRACE,   // }
    EQ,       // =
    END       // end of the line: always the last token, never written by the user
}