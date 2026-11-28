package core;

/*
This is what a solver outputs, it is the value of all variables in the ODESystem at every kth step
So our main output is a NxM matrix "y" (N-1 steps M variables),
y[k][i] gives the value of variable x_i at step k, apart from that we gotta pass the var names to the frame renderer.
*/

// Thought of using t_end and steps in the record instead of a t[] array but the solver will build and use the array
// anyway so why compute twice
public record Trajectory(String[] names, double[] t, double[][] y) {
    public Trajectory(ODESystem sys, double[] t, double[][]y) { this(sys.getNames(),t,y); }

    // The renderer will need the number of steps firstly
    public int getSteps() { return y.length - 1; }

    // It will also need to access value of a variable at every step
    public double[] getVarHistory(String name) throws IllegalArgumentException {
        int idx = -1;
        for (int i = 0; i < names.length; i++) {
            if (name.equals(names[i])) {
                idx = i;
                break;
            }
        }

        if (idx == -1) throw new IllegalArgumentException("ERROR: No such variable exists in the System.");

        double[] history = new double[y.length];
        for (int i = 0; i < y.length; i++) {
            history[i] = y[i][idx];
        }
        return history;
    }

    // It will also need the entire phase at a certain time step k 
    public double[] getPhaseAtStep(int k) throws IllegalArgumentException {
        if (k >= y.length) throw new IllegalArgumentException("ERROR: Only " + y.length + " steps exist.");
        else if (k < 0) throw new IllegalArgumentException("ERROR: Step couldn't be lesser than 0: " + k);

        else return y[k];
    }
}
