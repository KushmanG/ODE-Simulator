package expressions;
import java.util.*;

public interface Node {
    public double eval(Map<String, Double> lookupTable);
    public String tree();
}
