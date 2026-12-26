package DCS_FuzzyLab.Comparator;

import java.io.*;
import java.nio.file.*;
import java.util.Locale;

/** Lab 2 ex.1: sine/cosine in the existing comparator input generator. */
public class ComparatorInput {
    public static void generate(Path file,int samples) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        try(PrintWriter w=new PrintWriter(Files.newBufferedWriter(file))) {
            for(int k=0;k<samples;k++)w.printf(Locale.ROOT,"P0:%.6fF,P1:%.6fF%n",
                Math.sin(2*Math.PI*k/100),Math.cos(2*Math.PI*k/100));
        }
    }
    public static void main(String[] args) throws IOException {
        Path file=args.length>0?Paths.get(args[0]):DCS_FuzzyLab.Lab23.NetSupport.dataPath("comparator.txt");
        generate(file,200);System.out.println("Comparator sine/cosine input: "+file.toAbsolutePath());
    }
}
