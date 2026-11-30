package exceptions.parsingExceptions;

public class InvalidLimitsException extends ParseException {
    public InvalidLimitsException(int pos) {
        super(pos, "Expected an expression");
    }
}
