package tests;
import java.util.*;
import tokenizer.*;

public class TokenizerTest {
    public static void main(String[] args) {
        List<Token> test1 = Tokenizer.tokenize("\\sin{\\theta} + xy(za-\\xi_0)");
        System.out.println(test1);
        List<Token> test2 = Tokenizer.tokenize("x''''");
        System.out.println(test2);
    }
}
