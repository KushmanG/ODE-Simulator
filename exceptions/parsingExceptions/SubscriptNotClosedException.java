package exceptions.parsingExceptions;

// Thrown when a subscript opens with '{' but the line ends before the matching '}'
// e.g. "k_{12 + x" -> the '{' at col 3 is never closed
public class SubscriptNotClosedException extends ParseException {
    public SubscriptNotClosedException(int col) {
        super(col, "Subscript is missing its closing brace '}'");
    }
}