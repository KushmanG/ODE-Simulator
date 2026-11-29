package parser.exceptions;

public class MalformedNumberException extends ParseException {
    public MalformedNumberException(int col) {
        super(col, "Malformed Number: More than one '.'");
    }
}
