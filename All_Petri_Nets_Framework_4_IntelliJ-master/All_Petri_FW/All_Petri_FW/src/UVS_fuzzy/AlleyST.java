package UVS_fuzzy;

import Components.*;
import DataObjects.*;
import DataOnly.*;
import Enumerations.*;

/** ST alley in Sheet 3: P_i -> t_send -> P_out (Lane2.P_st). */
public class AlleyST {
    public static PetriNet createNet() {
        PetriNet pn = new PetriNet();
        pn.PetriNetName = "Alley ST - Project 3";
        pn.NetworkPort = 1089;
        pn.Delay = 1000;
        DataFuzzy input = new DataFuzzy();
        input.SetName("P_i");
       // input.SetValue(new Fuzzy(0.4F)); // One demo batch; subsequent inputs can be injected.
        pn.PlaceList.add(input);
        DataTransfer output = new DataTransfer();
        output.SetName("P_out");
        output.Value = new TransferOperation("localhost", "1085", "P_st");
        pn.PlaceList.add(output);
        PetriTransition send = new PetriTransition(pn);
        send.TransitionName = "t_send";
        send.InputPlaceName.add("P_i");
        GuardMapping guard = new GuardMapping();
        guard.condition = new Condition(send, "P_i", TransitionCondition.NotNull);
        guard.Activations.add(new Activation(send, "P_i", TransitionOperation.SendOverNetwork, "P_out"));
        send.GuardMappingList.add(guard);
        send.Delay = 0;
        pn.Transitions.add(send);
        return pn;
    }

    public static void main(String[] args) {
        PetriNetWindow frame = new PetriNetWindow(false);
        frame.petriNet = createNet();
        frame.setVisible(true);
    }
}
