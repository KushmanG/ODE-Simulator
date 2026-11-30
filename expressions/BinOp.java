package expressions;
import java.util.*;
import exceptions.evaluationExceptions.EvalException;

public class BinOp implements Node {
    // It has an operation (+/- etc) and.. a left child and a right child
    private final Node arg1;
    private final String operation;
    private final Node arg2;

    public BinOp(Node arg1, String op, Node arg2) {
        this.arg1 = arg1;
        this.operation = op;
        this.arg2 = arg2;
    }

    @Override 
    public double eval(Map<String,Double> lookup) {
        double Largument = arg1.eval(lookup);
        double Rargument = arg2.eval(lookup);

        return switch(operation) {
            case "+" -> Largument + Rargument;
            case "-" -> Largument - Rargument;
            case "*" -> Largument*Rargument;
            case "/" -> Largument/Rargument;
            case "^" -> Math.pow(Largument,Rargument);

            default -> throw new EvalException("Unknown operation: " + operation);
        };
    }

    @Override 
    public String tree() {
        return "(" + operation + " " + arg1.tree() + " " + arg2.tree() + ")"; 
    }
}
