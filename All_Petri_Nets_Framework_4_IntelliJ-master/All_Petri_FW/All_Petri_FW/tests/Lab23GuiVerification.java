import Components.*;
import DCS_FuzzyLab.OETPN_C.*;
import DCS_FuzzyLab.Lab23.NetSupport;
import DataObjects.DataTransfer;
import DataOnly.*;
import Interfaces.PetriObject;
import Utilities.LineChart;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import javax.imageio.ImageIO;
import javax.swing.*;
import org.jfree.chart.ChartPanel;
import org.jfree.data.category.CategoryDataset;

public final class Lab23GuiVerification {
    static void check(boolean v,String msg){if(!v)throw new AssertionError(msg);}
    static void edge(PetriNet n,String from,String to){
        for(PetriTransition t:n.Transitions){
            if(to.equals(t.TransitionName)&&t.InputPlaceName.contains(from))return;
            if(from.equals(t.TransitionName))for(GuardMapping g:t.GuardMappingList)for(Activation a:g.Activations)
                if(to.equals(a.OutputPlaceName)||(a.OutputPlaceNames!=null&&a.OutputPlaceNames.contains(to)))return;
        }
        throw new AssertionError("Missing model arc "+from+"->"+to);
    }
    public static void main(String[] args) throws Exception {
        Path out=Paths.get(args.length>0?args[0]:"lab23-gui-validation");Files.createDirectories(out);
        PetriNet pid=PIController.createPIDNet();
        String[][] pidEdges={{"T4","P12"},{"P12","T8"},{"T8","P13"},{"P7","T9"},{"P13","T9"},{"T9","P14"},{"P14","T3"}};

        for(String[] e:pidEdges)edge(pid,e[0],e[1]);
        Path file=out.resolve("reference.txt");OETPNInput.generate(file,40,10);List<String> lines=Files.readAllLines(file);
        check(lines.size()==40&&lines.get(9).equals("r:0.55F")&&lines.get(10).equals("r:0.35F"),"Wrong step position");
        if(GraphicsEnvironment.isHeadless()){System.out.println("PASS: PID branch arcs intact; reference step at sample 10. Classic window verified in the headful test.");return;}
        PetriNet plant=Plant.createNet(),controller=PIController.createPIDNet(),parent=OETPN.createNet();
        NetSupport.set(parent,"Cc_2_y",0);parent.SetInputFile(file.toString());
        Map<Integer,Integer> ports=new HashMap<>();List<ServerSocket> reservations=new ArrayList<>();
        try{for(PetriNet n:new PetriNet[]{plant,controller,parent}){ServerSocket s=new ServerSocket(0,50,InetAddress.getLoopbackAddress());reservations.add(s);ports.put(n.NetworkPort,s.getLocalPort());}}
        finally{for(ServerSocket s:reservations)s.close();}
        CountDownLatch receivers=new CountDownLatch(2),completed=new CountDownLatch(40);
        List<Float> references=Collections.synchronizedList(new ArrayList<>());
        for(PetriNet n:new PetriNet[]{plant,controller,parent}){
            n.NetworkPort=ports.get(n.NetworkPort);n.Delay=5;n.ShowLog=false;n.ShowLogInWindow=true;
            n.m_lDataLoadFinished=msg->{if(n!=parent&&msg.contains("Waiting For Commands"))receivers.countDown();};
            for(PetriObject p:n.PlaceList)if(p instanceof DataTransfer){TransferOperation r=((DataTransfer)p).Value;r.Port=""+ports.get(Integer.parseInt(r.Port));r.IP_Address=InetAddress.getLoopbackAddress().getHostAddress();}
        }
        PetriTransition error=NetSupport.transition(controller,"T2");
        error.GuardMappingList.get(0).Activations.add(0,new Activation(error){@Override public void Activate(){references.add(((Fuzzy)controller.util.GetFromListByName("P4",error.TempMarking).GetValue()).Value);}});
        PetriTransition send=NetSupport.transition(plant,"t_22");send.GuardMappingList.get(0).Activations.add(new Activation(send){@Override public void Activate(){completed.countDown();}});
        final PetriNetWindow[] windows=new PetriNetWindow[1];final LineChart[] chart=new LineChart[1];
        SwingUtilities.invokeAndWait(()->{
            windows[0]=new PetriNetWindow(false);windows[0].petriNet=pid;windows[0].setVisible(true);

            parent.ShowChart(new ArrayList<>(Arrays.asList("r","Cp_o_y")));
            for(Window w:Window.getWindows())if(w instanceof LineChart)chart[0]=(LineChart)w;
        });
        List<Thread> threads=new ArrayList<>();long start=System.nanoTime();
        try{
            for(PetriNet n:new PetriNet[]{plant,controller}){Thread t=new Thread(n);t.setDaemon(true);threads.add(t);t.start();}
            check(receivers.await(3,TimeUnit.SECONDS),"Receivers failed to bind");
            Thread t=new Thread(parent);t.setDaemon(true);threads.add(t);t.start();
            check(completed.await(12,TimeUnit.SECONDS),"Native file-driven PID did not finish all 40 samples");
            for(int k=0;k<40;k++)check(Math.abs(references.get(k)-(k<10?.55f:.35f))<.001,"Incorrect native step sample "+k);
            for(int wait=0;wait<20;wait++){
                final boolean[] updated={false};SwingUtilities.invokeAndWait(()->{
                    CategoryDataset data=((ChartPanel)chart[0].getContentPane()).getChart().getCategoryPlot().getDataset();
                    int row=data.getRowIndex("r");if(row>=0)for(int col=0;col<data.getColumnCount();col++){Number value=data.getValue(row,col);if(value!=null&&Math.abs(value.floatValue()-.35f)<.001)updated[0]=true;}
                });if(updated[0])break;if(wait==19)throw new AssertionError("Filtered chart never received .35");Thread.sleep(100);
            }
            SwingUtilities.invokeAndWait(()->{
                try{

                    for(String[] e:pidEdges)check(windows[0].hasDrawnArc(e[0],e[1]),"Classic PID display missing "+e[0]+"->"+e[1]);

                    for(int i=0;i<1;i++){JPanel panel=windows[i].diagramComponent();BufferedImage image=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();panel.paint(g);g.dispose();ImageIO.write(image,"png",out.resolve("PID-window.png").toFile());}
                    ChartPanel panel=(ChartPanel)chart[0].getContentPane();org.jfree.chart.ChartUtils.saveChartAsPNG(out.resolve("live-filtered-step.png").toFile(),panel.getChart(),1100,600);
                }catch(Exception ex){throw new RuntimeException(ex);}
            });
            System.out.printf(Locale.ROOT,"PASS: native TCP PID completed all 40 samples in %.2fs; .35 starts at sample 10; already-open filtered chart updated; classic professor window renders all PID arcs.%n",(System.nanoTime()-start)/1e9);
        }finally{
            for(PetriNet n:new PetriNet[]{plant,controller,parent})n.StopFlag=true;
            for(Thread t:threads)t.join(1000);
            SwingUtilities.invokeAndWait(()->{for(Window w:Window.getWindows())w.dispose();});
        }
    }
}
