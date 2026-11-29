package parser.exceptions;

public class EmptySubscriptException extends ParseException {
    public EmptySubscriptException(int col) {
        super(col, "Subscript is empty");
    }
}
