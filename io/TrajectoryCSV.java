package io;
import core.*;
import java.io.*;
import java.util.*;

public class TrajectoryCSV {
    public static void write(Trajectory tr, String path) throws IOException {
        try (PrintWriter out = new PrintWriter(new FileWriter(path))) {
            // Header line "t,x,v,..."
            StringBuilder header = new StringBuilder();
            header.append("t");
            for (String name : tr.names()) {
                header.append(",");
                header.append(name);
            }
            out.println(header);
            
            // Each line (numbers separated by commas)
            for (int i = 0; i < tr.y().length; i++) {
                StringBuilder line = new StringBuilder();
                double T = tr.t()[i];
                line.append(String.format(Locale.ROOT, "%.6f", T));
                for (int j = 0; j < tr.y()[i].length; j++) {
                    line.append(",");
                    line.append(String.format(Locale.ROOT, "%.6f", tr.y()[i][j]));
                }
                out.println(line);
            }
        } 
    }
}
