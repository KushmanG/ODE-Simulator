package exceptions.parsingExceptions;

public class InvalidCommandException extends ParseException {
    public InvalidCommandException(int col, String cmd) {
        super(col, "Invalid Command '" + cmd + "'");
    }
}
