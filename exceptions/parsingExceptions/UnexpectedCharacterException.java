package exceptions.parsingExceptions;

public class UnexpectedCharacterException extends ParseException {
    public UnexpectedCharacterException(int col, char c) {
        super(col, "Unexpected Character '" + c + "'");
    }
}
