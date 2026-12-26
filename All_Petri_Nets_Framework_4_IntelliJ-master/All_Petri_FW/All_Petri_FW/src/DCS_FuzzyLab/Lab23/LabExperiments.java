package DCS_FuzzyLab.Lab23;

import Components.*;
import DCS_FuzzyLab.Comparator.Comparator;
import DCS_FuzzyLab.Comparator.ComparatorInput;
import DCS_FuzzyLab.OETPN_C.*;
import java.nio.file.*;
import java.io.*;
import java.util.*;
import org.jfree.chart.*;
import org.jfree.data.xy.*;
import static DCS_FuzzyLab.Lab23.NetSupport.*;

/** Fuzzy 2 experiments only. Fuzzy 3 has been reset to its original source files. */
public final class LabExperiments {
    static final Locale L=Locale.ROOT;
    static final class Trace {
        final double[][] rows; final double mae,iae,tail;
        Trace(double[][] rows,double sum,double tail){this.rows=rows;iae=sum;mae=sum/rows.length;this.tail=tail;}
    }
    static Trace control(float a,float b,float q0,float q1,boolean pid,boolean notes,int count) throws Exception {
        PetriNet controller=pid?PIController.createPIDNet(notes):PIController.createNet(q0,q1,1.2f);
        PetriNet plant=Plant.createNet(a,b),parent=OETPN.createNet();
        set(parent,"Cc_2_y",0);
        for(int k=0;k<count;k++)parent.InputStrings.add("r:"+(k<count/2?.55f:.35f)+"F");
        TimedSimulation sim=new TimedSimulation(plant,controller,parent);
        List<double[]> rows=new ArrayList<>();double sum=0,tail=0;int samples=0;
        for(int tick=0;tick<count*40&&samples<count;tick++) {
            sim.tick();int received=sim.count(1080,"Cc_2_y");
            if(received>samples) {
                float r=samples<count/2?.55f:.35f,y=sim.last(1080,"Cc_2_y",0),u=sim.last(1082,"u",0);
                double e=r-y;sum+=Math.abs(e);if(samples>=count-10)tail+=Math.abs(e)/10;
                rows.add(new double[]{samples,r,y,u,e,sim.ticks});samples=received;
            }
        }
        if(samples!=count)throw new IllegalStateException("Control net stalled after "+samples+" samples");
        return new Trace(rows.toArray(new double[0][]),sum,tail);
    }
    static void csv(Path out,String header,double[][] rows) throws IOException {
        try(PrintWriter w=new PrintWriter(Files.newBufferedWriter(out))) {
            w.println(header);for(double[] row:rows){for(int i=0;i<row.length;i++)w.printf(L,(i==0?"":",")+"%.6f",row[i]);w.println();}
        }
    }
    static void chart(Path file,String title,String ylabel,double[][] rows,String[] names,int... columns) throws IOException {
        XYSeriesCollection ds=new XYSeriesCollection();
        for(int j=0;j<columns.length;j++){XYSeries s=new XYSeries(names[j]);for(double[] row:rows)s.add(row[0],row[columns[j]]);ds.addSeries(s);}
        ChartUtils.saveChartAsPNG(file.toFile(),ChartFactory.createXYLineChart(title,"sample / tick",ylabel,ds),1100,600);
    }
    static void comparator(Path out) throws Exception {
        Path input=out.resolve("comparator_input.txt");ComparatorInput.generate(input,200);
        PetriNet n=Comparator.createNet();n.SetInputFile(input.toString());TimedSimulation sim=new TimedSimulation(n);
        List<double[]> rows=new ArrayList<>();List<String> lines=Files.readAllLines(input);
        while(sim.loaded(n)<200||!n.ExecutionList.isEmpty()) {
            int before=sim.loaded(n);sim.tick();
            if(sim.loaded(n)>before) {
                String[] entries=lines.get(before).split(",");float x=Float.parseFloat(entries[0].split(":")[1]),y=Float.parseFloat(entries[1].split(":")[1]);
                rows.add(new double[]{before,x,y,place(n,"P5").GetValue()==null?Double.NaN:get(n,"P5"),place(n,"P6").GetValue()==null?Double.NaN:get(n,"P6")});
            }
        }
        double[][] data=rows.toArray(new double[0][]);csv(out.resolve("comparator.csv"),"k,P0_sin,P1_cos,P5,P6",data);
        chart(out.resolve("comparator.png"),"Existing Comparator: T0 -> T1 -> TOut","normalized",data,new String[]{"P0 sine","P1 cosine","P5","P6"},1,2,3,4);
    }
    static void tune(float a,float b,Path out,String label,PrintWriter report) throws Exception {
        float[] best={.8f,.2f};Trace initial=control(a,b,.8f,.2f,false,false,100),winner=initial;
        double[][] grid=new double[30][5];int index=0;
        for(float q0:new float[]{.2f,.35f,.5f,.65f,.8f})for(float q1:new float[]{-.4f,-.2f,0,.1f,.2f,.3f}) {
            Trace t=control(a,b,q0,q1,false,false,100);grid[index]=new double[]{index++,q0,q1,t.mae,t.tail};
            if(t.iae<winner.iae){winner=t;best=new float[]{q0,q1};}
        }
        csv(out.resolve(label+"_grid.csv"),"candidate,wP5,wP7,MAE,tail_MAE",grid);
        csv(out.resolve(label+"_initial.csv"),"k,r,y,u,error,tick",initial.rows);
        csv(out.resolve(label+"_tuned.csv"),"k,r,y,u,error,tick",winner.rows);
        chart(out.resolve(label+".png"),label+" - original PI topology","normalized",winner.rows,new String[]{"reference","output","command"},1,2,3);
        report.printf(L,"%s a=%.2f b=%.2f: initial MAE=%.6f; best of grid wP5=%.2f wP7=%.2f MAE=%.6f tail=%.6f%n",label,a,b,initial.mae,best[0],best[1],winner.mae,winner.tail);
    }
    public static void main(String[] args) throws Exception {
        Path out=Paths.get(args.length==0?"lab23-results":args[0]);Files.createDirectories(out);comparator(out);
        try(PrintWriter report=new PrintWriter(Files.newBufferedWriter(out.resolve("results.txt")))) {
            report.println("Revised results: original component nets; timed booking scheduler; queued in-process transport for deterministic export.");
            report.println("Native component main methods use PetriNetWindow, PetriNet.Start and real TCP DataTransfer ports.");
            tune(.5f,.7f,out,"PI_original",report);tune(.75f,.4f,out,"PI_modified",report);
            for(boolean notes:new boolean[]{false,true}) {
                Trace t=control(.5f,.7f,0,0,true,notes,100);String name=notes?"PID_PNG":"PID_Fig4_1";
                csv(out.resolve(name+".csv"),"k,r,y,u,error,tick",t.rows);
                chart(out.resolve(name+".png"),name+" - P12/P13/P14, T8[1]/T9","normalized",t.rows,new String[]{"reference","output","command"},1,2,3);
                report.printf(L,"%s: MAE=%.6f; gain P8->T5=%.1f%n",name,t.mae,notes?1.2:.7);
            }
            report.println("Fuzzy 3 reset: original RoomHeatingSystem sources restored; no heating extensions or experiments are active.");
        }
        System.out.println("Revised results: "+out.toAbsolutePath());
    }
}
