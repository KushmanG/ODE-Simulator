package solver;
import core.*;

// An integrator solves an ODE System from t = 0 (Virtual reference point at which the conditions are known) till tEnd 
// The time interval t = 0 to t = tEnd is divided into k steps
public interface Integrator {
    public Trajectory solve(ODESystem sys, double tEnd, int k);
}
