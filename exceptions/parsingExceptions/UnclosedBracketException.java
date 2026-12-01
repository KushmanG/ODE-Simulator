package exceptions.parsingExceptions;

public class UnclosedBracketException extends ParseException {
    public UnclosedBracketException(int col, String message) {
        super(col, message);
    }
}
