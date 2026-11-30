package expressions;
import java.util.*;

import exceptions.evaluationExceptions.EvalException;

// Num and Var were easy this one kinda needs some thinking (no shit buddy ~future Kushman)
// Idk if this shd be a record so I js used a class, doesn't matter
public class Func implements Node {
    // So for a standard function (sin/cos etc), it has a function name and an argument
    private final String name;
    private final Node arg; 

    public Func(String name, Node arg) {
        this.name = name;
        this.arg = arg;
    }

    @Override 
    public double eval(Map<String,Double> lookup) {
        double argument = arg.eval(lookup);
        return switch(name) {
            case "sin" -> Math.sin(argument);
            case "cos" -> Math.cos(argument);
            case "tan" -> Math.tan(argument);
            case "csc" -> 1/Math.sin(argument);
            case "sec" -> 1/Math.cos(argument);
            case "cot" -> 1/Math.tan(argument);

            case "arcsin" -> Math.asin(argument);
            case "arccos" -> Math.acos(argument);
            case "arctan" -> Math.atan(argument);

            case "sinh" -> Math.sinh(argument);
            case "cosh" -> Math.cosh(argument);
            case "tanh" -> Math.tanh(argument);

            case "exp" -> Math.exp(argument);
            case "ln" -> Math.log(argument);
            case "log" -> Math.log10(argument);
            case "sqrt" -> Math.sqrt(argument);

            case "abs" -> Math.abs(argument);
            case "sgn" -> Math.signum(argument);
            case "neg" -> (-1)*argument;

            default -> throw new EvalException("Unknown Function: " + name);
        };
    }

    @Override 
    public String tree() {
        return "(" + name + " " + arg.tree() + ")";
    }
}
