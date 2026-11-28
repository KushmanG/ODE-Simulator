package solver;

/*
Array maths shared by all integrators.
Package-private on purpose so that only the solver package can access it.
*/
final class Helper {
    static double[] multiply(double c, double[] arr) {
        double[] out = new double[arr.length];
        for (int i = 0; i < arr.length; i++) out[i] = c * arr[i];
        return out;
    }

    static double[] add(double[] a1, double[] a2) {
        if (a1.length != a2.length)
            throw new IllegalArgumentException("arrays must be the same size: " + a1.length + " vs " + a2.length);
        double[] out = new double[a1.length];
        for (int i = 0; i < a1.length; i++) out[i] = a1[i] + a2[i];
        return out;
    }
}