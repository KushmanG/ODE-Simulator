package exceptions.parsingExceptions;

public class DanglingBackslashException extends ParseException{
    public DanglingBackslashException(int col) {
        super(col, "Backslash followed by nothing.");
    }
}
