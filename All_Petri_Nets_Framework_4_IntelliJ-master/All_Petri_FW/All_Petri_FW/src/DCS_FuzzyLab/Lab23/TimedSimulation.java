package DCS_FuzzyLab.Lab23;

import Components.*;
import DataObjects.*;
import DataOnly.*;
import Enumerations.*;
import Interfaces.PetriObject;
import java.util.*;
import static DCS_FuzzyLab.Lab23.NetSupport.*;

/** Test/export adapter for the SAME nets as the native GUI. It respects the
 * booking scheduler's delays; only TCP transport is replaced by queued delivery.
 * The original nets/entry points keep their real SendOverNetwork activations. */
public final class TimedSimulation {
    public final Map<Integer,PetriNet> nets=new LinkedHashMap<>();
    public final Map<String,Float> latest=new HashMap<>();
    public final Map<String,Integer> deliveries=new HashMap<>();
    private final Queue<Runnable> messages=new ArrayDeque<>();
    private final Map<PetriNet,Integer> inputIndex=new IdentityHashMap<>();
    public int ticks;
    public TimedSimulation(PetriNet... components) {
        for(PetriNet n:components) {
            if(nets.put(n.NetworkPort,n)!=null)throw new IllegalArgumentException("Duplicate port: "+n.NetworkPort);
            n.ShowLog=false;n.ShowLogInWindow=false;n.ExecutionList=new ArrayList<>();
        }
        for(PetriNet n:components)for(PetriTransition t:n.Transitions)for(GuardMapping g:t.GuardMappingList)
            for(int i=0;i<g.Activations.size();i++) {
                Activation a=g.Activations.get(i);
                if(a.Operation==TransitionOperation.SendOverNetwork)g.Activations.set(i,new Activation(t,a.InputPlaceName,a.Operation,a.OutputPlaceName) {
                    @Override public void Activate() {
                        PetriObject source=n.util.GetFromListByName(a.InputPlaceName,t.TempMarking);
                        if(source==null)source=n.util.GetFromListByName(a.InputPlaceName,n.ConstantPlaceList);
                        if(source==null||source.GetValue()==null)throw new IllegalStateException("Missing outgoing token: "+a.InputPlaceName);
                        TransferOperation route=((DataTransfer)place(n,a.OutputPlaceName)).Value;
                        PetriNet destination=nets.get(Integer.parseInt(route.Port));
                        if(destination==null)throw new IllegalStateException("Missing receiver: "+route.Port);
                        if(source instanceof DataNetworkCommand) {
                            NetworkCommands command=((NetworkCommand)source.GetValue()).command;
                            messages.add(()->{if(command==NetworkCommands.Start)destination.PauseFlag=false;
                                else if(command==NetworkCommands.Pause)destination.PauseFlag=true;
                                else if(command==NetworkCommands.Stop)destination.StopFlag=true;});
                        } else {
                            float value=((Fuzzy)source.GetValue()).Value;
                            String key=destination.NetworkPort+":"+route.TargetPlaceName;
                            messages.add(()->{set(destination,route.TargetPlaceName,value);latest.put(key,value);deliveries.merge(key,1,Integer::sum);});
                        }
                    }
                });
            }
    }
    /** Same atomic-row readiness as the corrected native file loader. */
    public boolean feed(PetriNet n) {
        int index=inputIndex.getOrDefault(n,0);
        if(index>=n.InputStrings.size()||n.InputStrings.get(index)==null)return false;
        String[] entries=n.InputStrings.get(index).split(",");
        for(String entry:entries)if(place(n,entry.split(":",2)[0]).GetValue()!=null)return false;
        for(String entry:entries){String[] pair=entry.split(":",2);set(n,pair[0],Float.parseFloat(pair[1]));}
        inputIndex.put(n,index+1);return true;
    }
    public int loaded(PetriNet n){return inputIndex.getOrDefault(n,0);}
    public void tick() throws CloneNotSupportedException {
        while(!messages.isEmpty())messages.remove().run();
        for(PetriNet n:nets.values())if(!n.StopFlag&&!n.PauseFlag){feed(n);NetSupport.tick(n);}
        ticks++;
    }
    public float last(int port,String input,float fallback){return latest.getOrDefault(port+":"+input,fallback);}
    public int count(int port,String input){return deliveries.getOrDefault(port+":"+input,0);}
}
