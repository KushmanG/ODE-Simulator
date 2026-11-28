package solver;

import core.ODESystem;
import core.Trajectory;

/*
Formula:
    y_k+1 = y_k + hF(t_k, y_k)
*/
public class EulerIntegrator implements Integrator {
    public Trajectory solve(ODESystem sys, double tEnd, int k) {
        double[] initialValues = sys.getInitialValues();
        double[][] y = new double[k+1][sys.getVarCount()];
        double[] t = new double[k+1];

        double h = tEnd/k;
        t[0] = 0;
        y[0] = initialValues;

        for (int i = 0; i < k; i++) {
            t[i] = i * h;
            double[] z = sys.f().f(t[i], y[i]);
            y[i+1] = Helper.add(y[i], Helper.multiply(h,z));
        }

        t[k] = k*h;

        Trajectory traj = new Trajectory(sys, t, y);
        return traj;
    }
}
