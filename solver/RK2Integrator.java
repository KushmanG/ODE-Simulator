package solver;
/*
Formula:
    k1 = F(t_k, y_k)
    k2 = F(t_k + h/2, y_k + (h/2)k1)

    y_k+1 = y_k + hk2
*/

import core.ODESystem;
import core.Trajectory;

public class RK2Integrator implements Integrator {
    public Trajectory solve(ODESystem sys, double tEnd, int k) {
        double[] initialValues = sys.getInitialValues();
        double[][] y = new double[k+1][sys.getVarCount()];
        double[] t = new double[k+1];

        double h = tEnd/k;
        t[0] = 0;
        y[0] = initialValues;
        
        for (int i = 0; i < k; i++) {
            t[i] = i*h;
            double[] k1 = sys.f().f(t[i],y[i]);
            double[] k2 = sys.f().f(t[i] + h/2, Helper.add(y[i], Helper.multiply((h/2),k1)));

            y[i+1] = Helper.add(y[i], Helper.multiply(h,k2));
        }
        t[k] = h*k;
        Trajectory traj = new Trajectory(sys,t,y);
        return traj;
    }
}