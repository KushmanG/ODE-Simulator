package expressions;
import java.util.*;
import exceptions.evaluationExceptions.*;

// Again could've used a record but didn't feel like it (Can't feel it in the jellies)
public class Var implements Node {
    private final String name;

    public Var(String name) {
        this.name = name;
    }

    @Override 
    public double eval(Map<String,Double> lookupTable) {
        Double value = lookupTable.get(name);
        if (value == null) throw new EvalException("Unknown variable: " + name);
        return value;
    }

    // Vars are also always leaf nodes so js return it's name (like x or y)
    @Override 
    public String tree() {
        return name;
    }
}
