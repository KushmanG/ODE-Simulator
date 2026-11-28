package core;
import java.util.*;

/* 
We generalise an ODE to:
    dy/dt = F(t,y) [Design choice learnt from scipy.integrate]
y is a phase vector containing all the relevant variables in the phase space

This is what the SOLVER RECEIVES, an ODE system to be solved, it has 2 things:
    1. A Sequenced Map (To keep insertion order), mapped from Variable name to its initial value (t = 0)
    2. the RHS function F
*/

public record ODESystem(SequencedMap<String,Double> y0, F f) {
    @FunctionalInterface 
    public interface F {
        double[] f(double t, double[] y);
    }

    // Count the number of variables
    public int getVarCount() {
        return y0.size();
    }
    public String[] getNames() {
        return y0.keySet().toArray(new String[0]);
    }

    public double[] getInitialValues() {
        Double[] boxed = y0.values().toArray(new Double[0]);
        double[] primitive = Arrays.stream(boxed).mapToDouble(Double::doubleValue).toArray();
        return primitive;
    }
}