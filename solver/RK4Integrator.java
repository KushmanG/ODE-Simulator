package solver;
/*
Formula (classic Runge-Kutta, 4th order):
    k1 = F(t_k, y_k)
    k2 = F(t_k + h/2, y_k + (h/2)k1)
    k3 = F(t_k + h/2, y_k + (h/2)k2)
    k4 = F(t_k + h, y_k + h k3)

    y_k+1 = y_k + (h/6)(k1 + 2k2 + 2k3 + k4)
*/

import core.ODESystem;
import core.Trajectory;

public class RK4Integrator implements Integrator {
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
            double[] k3 = sys.f().f(t[i] + h/2, Helper.add(y[i], Helper.multiply(h/2,k2)));
            double[] k4 = sys.f().f(t[i] + h, Helper.add(y[i], Helper.multiply(h,k3)));

            double[] a1 = Helper.add(k2,k3);
            double[] a2 = Helper.multiply(2, a1);
            double[] a3 = Helper.add(k1,k4);
            double[] a4 = Helper.add(a2,a3);
            double[] a5 = Helper.multiply(h/6, a4);

            y[i+1] = Helper.add(y[i], a5);
        }
        t[k] = h*k;
        Trajectory traj = new Trajectory(sys,t,y);
        return traj;
    }
}
