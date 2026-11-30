package exceptions.parsingExceptions;

public class EmptySubscriptException extends ParseException {
    public EmptySubscriptException(int col) {
        super(col, "Subscript is empty");
    }
}
