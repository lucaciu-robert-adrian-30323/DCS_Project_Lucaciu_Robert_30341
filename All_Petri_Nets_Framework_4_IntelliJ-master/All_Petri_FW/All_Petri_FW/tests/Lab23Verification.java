import Components.*;
import DataObjects.*;
import DataOnly.*;
import Interfaces.PetriObject;
import Enumerations.*;
import DCS_FuzzyLab.Comparator.Comparator;
import DCS_FuzzyLab.Comparator.ComparatorInput;
import DCS_FuzzyLab.OETPN_C.*;
import DCS_FuzzyLab.Lab23.*;
import Utilities.DataOverNetwork;
import java.net.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import static DCS_FuzzyLab.Lab23.NetSupport.*;

public final class Lab23Verification {
    static int checks;
    static void check(boolean v,String msg){checks++;if(!v)throw new AssertionError(msg);}
    static void near(float a,float b){check(Math.abs(a-b)<.006f,a+" != "+b);}
    static void arc(PetriNet n,String transition,String in,float weight,String out) {
        PetriTransition t=transition(n,transition);boolean found=false;
        for(GuardMapping g:t.GuardMappingList)for(Activation a:g.Activations) {
            if(a.InputPlaceNamesWithWeight!=null&&a.OutputPlaceNames.contains(out))
                for(PlaceNameWithWeight p:a.InputPlaceNamesWithWeight)if(p.PlaceName.equals(in)&&Math.abs(p.Weight-weight)<.0001)found=true;
        }
        check(found,"Missing scheme arc: "+in+" -> "+transition+" -> "+out);
    }
    static void topology() {
        PetriNet comparator=Comparator.createNet();check(comparator.Transitions.size()==3,"Original comparator transitions");
        for(String p:new String[]{"P0","P1","P2","P3","P4","P5","P6"})check(place(comparator,p)!=null,"Comparator place "+p);
        arc(comparator,"T0","P0",1,"P2");arc(comparator,"T1","P2",1,"P3");arc(comparator,"T1","P2",1,"P4");
        PetriNet defaultController=PIController.createNet();
        check(transition(defaultController,"T8")!=null&&transition(defaultController,"T9")!=null,"PIController default must include the D branch");
        arc(defaultController,"T5","P8",1.2f,"P9");
        check(PIController.createNet(.8f,.2f,1.2f).Transitions.size()==8,"Original PI mode must remain available");
        PetriNet pid=PIController.createPIDNet();
        for(int i=0;i<=14;i++)check(place(pid,"P"+i)!=null,"PID P"+i);
        for(int i=0;i<=9;i++)check(transition(pid,"T"+i)!=null,"PID T"+i);
        arc(pid,"T4","P6",1,"P7");arc(pid,"T4","P6",1,"P12");arc(pid,"T8","P12",1,"P13");
        arc(pid,"T9","P7",.8f,"P14");arc(pid,"T9","P13",.2f,"P14");arc(pid,"T3","P14",.2f,"P8");arc(pid,"T5","P8",.7f,"P9");
        check(transition(pid,"T4").Delay==1&&transition(pid,"T8").Delay==1&&transition(pid,"T6").Delay==1,"PID timed memory");
        arc(PIController.createPIDNet(true),"T5","P8",1.2f,"P9");

    }
    static void comparator() throws Exception {
        PetriNet n=Comparator.createNet();set(n,"P0",-.5f);set(n,"P1",.5f);tick(n);
        check(place(n,"P5").GetValue()!=null&&place(n,"P6").GetValue()==null,"Comparator less branch");
        set(n,"P0",.5f);set(n,"P1",-.5f);tick(n);check(place(n,"P5").GetValue()==null&&place(n,"P6").GetValue()!=null,"Comparator greater branch");
        set(n,"P0",.5f);set(n,"P1",.5f);tick(n);check(place(n,"P5").GetValue()==null&&place(n,"P6").GetValue()==null,"Comparator stale equality outputs");
        set(n,"P0",.05f);set(n,"P1",0);tick(n);check(place(n,"P5").GetValue()==null&&place(n,"P6").GetValue()==null,"Comparator epsilon");
        // Execute the NATIVE file reader, not just the deterministic export adapter.
        Path file=Files.createTempFile("lab23-comparator-",".txt");
        try {
            ComparatorInput.generate(file,200);PetriNet nativeNet=Comparator.createNet();nativeNet.NetworkPort=0;nativeNet.Delay=0;nativeNet.SetInputFile(file.toString());
            List<float[]> seen=new ArrayList<>();PetriTransition t=transition(nativeNet,"T0");
            t.GuardMappingList.get(0).Activations.add(new Activation(t){@Override public void Activate(){
                Fuzzy p0=(Fuzzy)nativeNet.util.GetFromListByName("P0",t.TempMarking).GetValue();
                Fuzzy p1=(Fuzzy)nativeNet.util.GetFromListByName("P1",t.TempMarking).GetValue();seen.add(new float[]{p0.Value,p1.Value});
            }});
            nativeNet.Start();check(seen.size()==200,"File reader skipped sine/cosine rows: "+seen.size());
            for(int k=0;k<200;k++){near(seen.get(k)[0],(float)Math.sin(2*Math.PI*k/100));near(seen.get(k)[1],(float)Math.cos(2*Math.PI*k/100));}
        }finally{Files.deleteIfExists(file);}
    }
    static void plantTiming() throws Exception {
        PetriNet p=Plant.createNet(.5f,.7f);set(p,"u",.5f);tick(p);
        check(place(p,"x").GetValue()==null,"Plant fired before Delay=1 elapsed");
        // Remove only the network consumer for this isolated timing check.
        p.Transitions.remove(transition(p,"t_22"));tick(p);near(get(p,"x"),.35f);

    }
    static void history() throws Exception {
        PetriNet pid=PIController.createPIDNet(),sink=net("parent sink");sink.NetworkPort=1080;add(sink,"Cc_1_c",null);
        List<float[]> history=new ArrayList<>();PetriTransition t9=transition(pid,"T9");
        t9.GuardMappingList.get(0).Activations.add(0,new Activation(t9){@Override public void Activate(){
            history.add(new float[]{((Fuzzy)pid.util.GetFromListByName("P7",t9.TempMarking).GetValue()).Value,
                ((Fuzzy)pid.util.GetFromListByName("P13",t9.TempMarking).GetValue()).Value});
        }});
        TimedSimulation sim=new TimedSimulation(pid,sink);int expected=0;
        for(float r:new float[]{.5f,0,-.5f}) {
            set(pid,"P2",0);set(pid,"P4",r);expected++;
            for(int i=0;i<30&&sim.count(1080,"Cc_1_c")<expected;i++)sim.tick();
            check(sim.count(1080,"Cc_1_c")==expected,"PID branch deadlock");
        }
        check(history.size()>=3,"PID history never propagated");
        near(history.get(0)[0],0);near(history.get(0)[1],0);
        near(history.get(1)[0],.5f);near(history.get(1)[1],0);
        near(history.get(2)[0],0);near(history.get(2)[1],.5f);

    }
    static void nativeControl() throws Exception {
        PetriNet plant=Plant.createNet(),controller=PIController.createPIDNet(),parent=OETPN.createNet();
        set(parent,"Cc_2_y",0);
        // More source rows than observed samples keep the source alive while the final response returns.
        for(int k=0;k<30;k++)parent.InputStrings.add("r:"+(k<5?.55f:.35f)+"F");parent.InputStrings.add(null);
        Map<Integer,Integer> ports=new HashMap<>();List<ServerSocket> reserved=new ArrayList<>();
        try {
            for(PetriNet n:new PetriNet[]{plant,controller,parent}) {
                ServerSocket socket=new ServerSocket(0,50,InetAddress.getLoopbackAddress());reserved.add(socket);ports.put(n.NetworkPort,socket.getLocalPort());
            }
            for(PetriNet n:new PetriNet[]{plant,controller,parent}) {
                n.NetworkPort=ports.get(n.NetworkPort);n.Delay=1;n.ShowLog=false;n.ShowLogInWindow=true;
                for(PetriObject p:n.PlaceList)if(p instanceof DataTransfer) {
                    TransferOperation r=((DataTransfer)p).Value;r.Port=""+ports.get(Integer.parseInt(r.Port));r.IP_Address=InetAddress.getLoopbackAddress().getHostAddress();
                }
            }
        }finally{for(ServerSocket s:reserved)s.close();}
        java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(3);
        java.util.concurrent.CountDownLatch outputs=new java.util.concurrent.CountDownLatch(10);
        List<Float> observed=Collections.synchronizedList(new ArrayList<>());
        PetriTransition send=transition(plant,"t_22");
        send.GuardMappingList.get(0).Activations.add(new Activation(send){@Override public void Activate(){
            observed.add(((Fuzzy)plant.util.GetFromListByName("y",send.TempMarking).GetValue()).Value);outputs.countDown();
        }});
        for(PetriNet n:new PetriNet[]{plant,controller,parent})n.m_lDataLoadFinished=msg->{if(msg.contains("Waiting For Commands"))ready.countDown();};
        List<Thread> threads=new ArrayList<>();
        try {
            for(PetriNet n:new PetriNet[]{plant,controller,parent}){Thread t=new Thread(n,"native-lab23-"+n.PetriNetName);t.setDaemon(true);threads.add(t);t.start();}
            check(ready.await(3,java.util.concurrent.TimeUnit.SECONDS),"Native TCP receivers did not bind");
            check(outputs.await(8,java.util.concurrent.TimeUnit.SECONDS),"Native OETPN/PID/Plant TCP loop stalled");
            check(observed.size()>=10,"Native plant output count");
            for(float value:new ArrayList<>(observed))check(Float.isFinite(value)&&Math.abs(value)<=1,"Native PID output range");
        }finally{
            for(PetriNet n:new PetriNet[]{plant,controller,parent})n.StopFlag=true;
            for(Thread t:threads)t.join(1000);
        }
    }
    static void htcPI() throws Exception {
        PetriNet n = DCS_FuzzyLab.RoomHeatingSystem.HTC.createNet();
        check(n.Transitions.size()==9, "HTC PI has T0 through T8");
        arc(n,"T7","P4",1,"P10"); arc(n,"T7","P4",1,"P12");
        arc(n,"T6","P12",1,"P9");
        arc(n,"T8","P10",.3f,"P11"); arc(n,"T8","P9",-.2f,"P11");
        arc(n,"T4","P11",1.2f,"P7"); arc(n,"T4","P6",1,"P8");
        check(!transition(n,"T4").InputPlaceName.contains("P4"), "HTC old direct error arc removed");
        check(transition(n,"T6").Delay==1 && transition(n,"T5").Delay==1,
              "HTC previous-error and previous-command memories have delay 1");
        // Exercise the real scheduler and FLRS on three successive error samples.
        // Isolate the PI block: no input-file reader or TCP receiver is needed here.
        n.Transitions.removeIf(t -> t.TransitionName.equals("T0") || t.TransitionName.equals("T1")
                              || t.TransitionName.equals("T2") || t.TransitionName.equals("T3"));
        n.ShowLog=false; n.ShowLogInWindow=false; n.ExecutionList=new ArrayList<>();
        float[] errors={.5f,.25f,.25f};
        float[] commands={.18f,.15f,.18f};
        for(int sample=0;sample<errors.length;sample++) {
            set(n,"P4",errors[sample]);
            int limit=0;
            while(place(n,"P7").GetValue()==null && limit++<20) tick(n);
            check(place(n,"P7").GetValue()!=null,"HTC PI block stalled at sample "+sample);
            near(get(n,"P7"),commands[sample]);
            place(n,"P7").SetValue(null);
            for(int j=0;j<5;j++) tick(n);
            near(get(n,"P9"),errors[sample]);
            near(get(n,"P6"),commands[sample]);
        }
    }

    static void htcDemo() throws Exception {
        Path input=Files.createTempFile("lab23-htc-demo-", ".txt");
        try {
            PetriNet[] nets=Lab23Demo.createHTCDemo(input,180,90);
            check(nets.length==2,"HTC demo opens tank and controller");
            check(Files.readAllLines(input).size()==180,"HTC reference sample count");
            for(GuardMapping g:transition(nets[0],"t_22").GuardMappingList)
                for(Activation a:g.Activations) check(!"sendHeat".equals(a.OutputPlaceName),"Standalone demo must not require RoomPlant");
            TimedSimulation simulation=new TimedSimulation(nets);
            float beforeStep=Float.NaN;
            for(int tick=0;tick<3000;tick++) {
                simulation.tick();
                if(simulation.count(1083,"P3")==89) beforeStep=simulation.last(1083,"P3",Float.NaN);
            }
            check(simulation.loaded(nets[1])==180,"HTC demo skipped reference rows");
            check(simulation.count(1081,"u")==180,"HTC demo lost control commands");
            check(simulation.count(1083,"P3")==180,"Tank feedback did not return to HTC");
            float finalTemperature=simulation.last(1083,"P3",Float.NaN);
            // Membership degrees are rounded to two decimals by FuzzyVector.
            // With the unchanged HTC weights, tiny increments vanish near the reference.
            check(Math.abs(finalTemperature-.35f)<.03f,"HTC temperature too far from reference: "+finalTemperature);
            check(beforeStep-finalTemperature>.004f,"Tank did not follow the downward reference step");
            check(!HeaterTankDemoOriginalMissingRoomOutput(),"Original tank must retain room output");
        } finally { Files.deleteIfExists(input); }
    }
    static boolean HeaterTankDemoOriginalMissingRoomOutput() {
        PetriNet original=DCS_FuzzyLab.RoomHeatingSystem.HeaterTankPlant.createNet();
        for(GuardMapping g:transition(original,"t_22").GuardMappingList)
            for(Activation a:g.Activations) if("sendHeat".equals(a.OutputPlaceName)) return false;
        return true;
    }

    static void orcDemo() throws Exception {
        Path input=Files.createTempFile("lab23-orc-", ".txt");
        try {
            PetriNet orc=DCS_FuzzyLab.RoomHeatingSystem.ORC.createNet();
            PetriNet receiver=net("HTC reference receiver");
            receiver.NetworkPort=1083;
            add(receiver,"P1",null);
            float[] weather={-1f,-.5f,0f,.5f,1f};
            DCS_FuzzyLab.RoomHeatingSystem.WheatherInput.writeORC(input,weather);
            orc.SetInputFile(input.toString());
            TimedSimulation rules=new TimedSimulation(orc,receiver);
            for(int i=0;i<weather.length;i++) {
                for(int tick=0;tick<10 && rules.count(1083,"P1")<=i;tick++) rules.tick();
                check(rules.count(1083,"P1")==i+1,"ORC did not deliver sample "+i);
                near(get(receiver,"P1"),-weather[i]);
            }

            PetriNet[] heating=Lab23Demo.createORCDemo(input,12,6);
            check(heating[1].InputStrings.isEmpty(),"HTC must receive its reference from ORC");
            TimedSimulation loop=new TimedSimulation(heating);
            for(int tick=0;tick<300;tick++) {
                // Model the demo's 200 ms weather source and 50 ms feedback nets.
                heating[2].PauseFlag=tick%4!=0;
                loop.tick();
            }
            check(loop.count(1083,"P1")==12,"ORC weather samples were lost");
            check(loop.count(1081,"u")==12,"HTC did not send one command per ORC reference");
            check(loop.count(1083,"P3")==12,"Tank feedback did not reach HTC");
            near(loop.last(1083,"P1",Float.NaN),.40f);
        } finally { Files.deleteIfExists(input); }
    }

    public static void main(String[] args) throws Exception {
        topology();comparator();plantTiming();history();htcPI();htcDemo();orcDemo();nativeControl();
        System.out.println("PASS: "+checks+" checks: Fuzzy 2 comparator + 200 native input rows; PI/PID scheme arcs, delayed error history, HTC PI purple branch, closed-loop tank demo, ORC weather references and native TCP control loop.");
    }
}
