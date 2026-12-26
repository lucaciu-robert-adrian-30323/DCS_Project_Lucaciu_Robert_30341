package DCS_FuzzyLab.OETPN_C;
import java.io.*;
import java.nio.file.*;
public class OETPNInput {
    public static void generate(Path file,int count) throws IOException {
        generate(file,count,count/2);
    }
    public static void generate(Path file,int count,int stepAt) throws IOException {
        if(stepAt<1||stepAt>=count)throw new IllegalArgumentException("stepAt must be between 1 and count-1");
        Files.createDirectories(file.toAbsolutePath().getParent());
        try(PrintWriter out=new PrintWriter(Files.newBufferedWriter(file))) {
            for(int k=0;k<count;k++)out.println("r:"+(k<stepAt?.55f:.35f)+"F");
        }
    }
    public static void main(String[] args) throws IOException {
        int stepAt=args.length>0?Integer.parseInt(args[0]):25;
        int count=args.length>1?Integer.parseInt(args[1]):60;
        generate(DCS_FuzzyLab.Lab23.NetSupport.dataPath("OETPNInput.txt"),count,stepAt);
        System.out.println("Referinta .55 -> .35 dupa "+stepAt+" esantioane de intrare; total="+count+". Nu sunt tick-uri interne.");
    }
}
