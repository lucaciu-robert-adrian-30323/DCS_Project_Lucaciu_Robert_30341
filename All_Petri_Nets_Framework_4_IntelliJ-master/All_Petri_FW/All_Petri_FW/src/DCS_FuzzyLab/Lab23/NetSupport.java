package DCS_FuzzyLab.Lab23;

import Components.*;
import DataObjects.DataFuzzy;
import DataOnly.*;
import Enumerations.*;
import Interfaces.PetriObject;
import java.util.*;

/** Small builders for the real framework, not a replacement fuzzy engine. */
public final class NetSupport {
    private NetSupport() {}
    public static float clip(float x) { return Math.max(-1, Math.min(1, x)); }
    public static PetriNet net(String name) {
        PetriNet n = new PetriNet(); n.PetriNetName = name;
        n.ShowLog = false; n.ShowLogInWindow = false; n.Delay = 0;
        return n;
    }
    public static PetriObject place(PetriNet n, String name) {
        return n.PlaceList.stream().filter(p -> p.GetName().equals(name)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unknown place: " + name));
    }
    public static void add(PetriNet n, String name, Float value) {
        if (n.PlaceList.stream().anyMatch(p -> p.GetName().equals(name))) return;
        DataFuzzy p = new DataFuzzy(); p.SetName(name);
        if (value != null) p.SetValue(new Fuzzy(clip(value)));
        n.PlaceList.add(p);
    }
    public static void set(PetriNet n, String name, float value) {
        if (!Float.isFinite(value)) throw new IllegalArgumentException("Non-finite signal");
        place(n, name).SetValue(new Fuzzy(clip(value)));
    }
    public static float get(PetriNet n, String name) {
        return ((Fuzzy)place(n, name).GetValue()).Value;
    }
    public static PetriTransition transition(PetriNet n, String name) {
        return n.Transitions.stream().filter(t -> t.TransitionName.equals(name)).findFirst().orElseThrow();
    }
    public static java.nio.file.Path dataPath(String name) {
        return java.nio.file.Paths.get(System.getProperty("dcs.inputDir", "PetriInputData"), name);
    }
    public static void show(PetriNet n) {
        n.ShowLogInWindow=true; // restore the professor's classic log + Petri diagram window
        Components.PetriNetWindow frame=new Components.PetriNetWindow(false);
        frame.petriNet=n; frame.setVisible(true);
    }
    public static FLRS unary(float[] values, boolean duplicate) {
        FV[] rules = new FV[5];
        for (int i=0;i<5;i++) rules[i] = duplicate ? new FV(zone(values[i]),zone(values[i])) : new FV(zone(values[i]));
        return new FLRS(rules);
    }
    public static FZ zone(float x) { return FZ.values()[Math.round((clip(x)+1)*2)]; }
    public static FLRS identity(boolean duplicate) { return unary(new float[]{-1,-.5f,0,.5f,1},duplicate); }
    public static FLRS binary(boolean subtract, boolean duplicate) {
        FV[] rules = new FV[25];
        for(int i=0;i<5;i++) for(int j=0;j<5;j++) {
            FZ z=zone((i-2)*.5f + (subtract ? -1 : 1)*(j-2)*.5f);
            rules[5*i+j]=duplicate ? new FV(z,z) : new FV(z);
        }
        return new FLRS(rules);
    }
    public static PetriTransition flrs(PetriNet n, String name, int delay, FLRS table,
            String[] inputs, float[] weights, String... outputs) {
        PetriTransition t = new PetriTransition(n); t.TransitionName=name; t.Delay=delay;
        GuardMapping g = new GuardMapping(); Condition tail=null;
        ArrayList<PlaceNameWithWeight> arcs=new ArrayList<>();
        for(int i=0;i<inputs.length;i++) {
            add(n,inputs[i],null); t.InputPlaceName.add(inputs[i]);
            Condition c=new Condition(t,inputs[i],TransitionCondition.NotNull);
            if(tail==null) g.condition=c; else tail.SetNextCondition(LogicConnector.AND,c);
            tail=c; arcs.add(new PlaceNameWithWeight(inputs[i],weights[i]));
        }
        for(String out:outputs) add(n,out,null);
        g.Activations.add(new Activation(t,table,arcs,TransitionOperation.FLRS,new ArrayList<>(Arrays.asList(outputs))));
        t.GuardMappingList.add(g); n.Transitions.add(t); return t;
    }
    public static void fire(PetriNet n,String name) throws CloneNotSupportedException {
        PetriTransition t=n.Transitions.stream().filter(x->x.TransitionName.equals(name)).findFirst().orElseThrow();
        if(!t.CheckConditions()) throw new IllegalStateException(n.PetriNetName+": disabled "+name);
        t.BookTokens(); t.Activate();
    }
    /** One tick of the booking loop in PetriNet.Start(), including real Delay values. */
    public static void tick(PetriNet n) throws CloneNotSupportedException {
        if(n.PauseFlag) return;
        if(n.ExecutionList==null)n.ExecutionList=new ArrayList<>();
        n.CheckTransitions();
        for(int i=0;i<n.ExecutionList.size();i++) {
            PetriTransition t=n.ExecutionList.get(i);
            if(t.InitialDelay==0){t.Activate();n.CheckTransitions();}
            t.InitialDelay--;
        }
        n.ExecutionList.removeIf(t->t.InitialDelay<0);
    }
}
