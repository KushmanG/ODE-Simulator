package expressions;
import java.util.*;

// Could've used a record but didn't feel like it (gut feeling)
public class Num implements Node {
    private final String name;
    private final double value;

    public Num(String name, double val) {
        this.name = name;
        this.value = val;
    }

    @Override 
    public double eval(Map<String,Double> lookupTable) {
        return value;
    }

    // Num is always a leaf node so I js need to return the Num's name
    @Override 
    public String tree() {
        return name;
    }
}
