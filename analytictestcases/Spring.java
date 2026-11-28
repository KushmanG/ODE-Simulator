package analytictestcases;
import solver.*;
import io.*;
import java.io.*;
import java.util.*;

import core.*;

/*
Mathematical representation of a spring:
x" = -x (Let k = 1 here)
x(0) = 1;
x'(0) = 0;
x(t) = cos(t);
*/

public class Spring {
    public static void main(String[] args) {
        SequencedMap<String,Double> y0 = new LinkedHashMap<>();
        y0.put("x",1.0);
        y0.put("v",0.0);
        ODESystem spring = new ODESystem(y0, (t,y) -> new double[]{y[1], -y[0]});

        Integrator euler = new EulerIntegrator();
        Integrator rk4 = new RK4Integrator();

        new File("output").mkdirs();
        for (int steps : new int[]{63, 126, 252, 628}) {
            String pathEuler = "analytictestcases/output/SpringEuler_" + steps + ".csv";
            String pathRK4 = "analytictestcases/output/SpringRK4_" + steps + ".csv";
            Trajectory trE = euler.solve(spring, 2 * Math.PI, steps);
            Trajectory trR = rk4.solve(spring, 2*Math.PI, steps);
            try {
                TrajectoryCSV.write(trE, pathEuler);
                System.out.println("Saved " + pathEuler);
                TrajectoryCSV.write(trR, pathRK4);
                System.out.println("Saved " + pathRK4);
            } catch (IOException e) {
                System.err.println("Could not save file: " + e.getMessage());
                System.exit(1);
            }
        }
        
    }
}
