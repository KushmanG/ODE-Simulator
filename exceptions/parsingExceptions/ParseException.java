package exceptions.parsingExceptions;

public class ParseException extends RuntimeException {
    private final int col;

    public ParseException(int col, String message) {
        super(message);     // the parent stores the message; getMessage() returns it
        this.col = col;
    }

    public int getCol() { return col; }
}