package DCS_FuzzyLab.RoomHeatingSystem;

import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.Arrays;
import Components.Activation;
import Components.Condition;
import Components.GuardMapping;
import Components.PetriNet;
import Components.PetriNetWindow;
import Components.PetriTransition;
import DataObjects.DataFuzzy;
import DataObjects.DataTransfer;
import DataOnly.FLRS;
import DataOnly.FV;
import DataOnly.Fuzzy;
import DataOnly.PlaceNameWithWeight;
import DataOnly.TransferOperation;
import Enumerations.FZ;
import Enumerations.LogicConnector;
import Enumerations.TransitionCondition;
import Enumerations.TransitionOperation;

public class ORC {
    public static PetriNet createNet() {
        PetriNet pn = new PetriNet();
        pn.PetriNetName = "ORC";
        pn.NetworkPort = 1084;
        pn.Delay = 200;

        // T0: both outputs copy the second input (outside temperature).
        FV[] readerRules = new FV[25];
        FZ[] zones = {FZ.NL, FZ.NM, FZ.ZR, FZ.PM, FZ.PL};
        for (int i = 0; i < readerRules.length; i++) {
            FZ zone = zones[i % zones.length];
            readerRules[i] = new FV(zone, zone);
        }
        FLRS reader = new FLRS(readerRules);
        FLRS identity = new FLRS(new FV(FZ.NL), new FV(FZ.NM), new FV(FZ.ZR),
                                new FV(FZ.PM), new FV(FZ.PL));
        FLRS waterReference = new FLRS(new FV(FZ.PL), new FV(FZ.PM), new FV(FZ.ZR),
                                      new FV(FZ.NM), new FV(FZ.NL));

        DataFuzzy p0 = new DataFuzzy();
        p0.SetName("P0");
        p0.SetValue(new Fuzzy(0F));
        pn.PlaceList.add(p0);
        for (String name : Arrays.asList("P1", "P2", "P3", "P4")) {
            DataFuzzy place = new DataFuzzy();
            place.SetName(name);
            pn.PlaceList.add(place);
        }
        DataTransfer p5 = new DataTransfer();
        p5.SetName("P5");
        p5.Value = new TransferOperation("localhost", "1083", "P1");
        pn.PlaceList.add(p5);

        // T0: P0 + P1 -> P2 and P3.
        PetriTransition t0 = new PetriTransition(pn);
        t0.TransitionName = "T0";
        t0.InputPlaceName.add("P0");
        t0.InputPlaceName.add("P1");
        GuardMapping grdT0 = new GuardMapping();
        grdT0.condition = new Condition(t0, "P0", TransitionCondition.NotNull);
        grdT0.condition.SetNextCondition(LogicConnector.AND,
            new Condition(t0, "P1", TransitionCondition.NotNull));
        ArrayList<PlaceNameWithWeight> input0 = new ArrayList<>();
        input0.add(new PlaceNameWithWeight("P0", 1F));
        input0.add(new PlaceNameWithWeight("P1", 1F));
        grdT0.Activations.add(new Activation(t0, reader, input0, TransitionOperation.FLRS,
            new ArrayList<>(Arrays.asList("P2", "P3"))));
        t0.GuardMappingList.add(grdT0);
        t0.Delay = 0;
        pn.Transitions.add(t0);

        // T1[1]: P2 -> P0, enabling the next sample.
        PetriTransition t1 = new PetriTransition(pn);
        t1.TransitionName = "T1";
        t1.InputPlaceName.add("P2");
        GuardMapping grdT1 = new GuardMapping();
        grdT1.condition = new Condition(t1, "P2", TransitionCondition.NotNull);
        ArrayList<PlaceNameWithWeight> input1 = new ArrayList<>();
        input1.add(new PlaceNameWithWeight("P2", 1F));
        grdT1.Activations.add(new Activation(t1, identity, input1, TransitionOperation.FLRS,
            new ArrayList<>(Arrays.asList("P0"))));
        t1.GuardMappingList.add(grdT1);
        t1.Delay = 1;
        pn.Transitions.add(t1);

        // T2: P3 -> P4 through the inverse weather-to-water table.
        PetriTransition t2 = new PetriTransition(pn);
        t2.TransitionName = "T2";
        t2.InputPlaceName.add("P3");
        GuardMapping grdT2 = new GuardMapping();
        grdT2.condition = new Condition(t2, "P3", TransitionCondition.NotNull);
        ArrayList<PlaceNameWithWeight> input2 = new ArrayList<>();
        input2.add(new PlaceNameWithWeight("P3", 1F));
        grdT2.Activations.add(new Activation(t2, waterReference, input2, TransitionOperation.FLRS,
            new ArrayList<>(Arrays.asList("P4"))));
        t2.GuardMappingList.add(grdT2);
        t2.Delay = 0;
        pn.Transitions.add(t2);

        // T3: P4 -> P5, sending the reference to HTC.P1.
        PetriTransition t3 = new PetriTransition(pn);
        t3.TransitionName = "T3";
        t3.InputPlaceName.add("P4");
        GuardMapping grdT3 = new GuardMapping();
        grdT3.condition = new Condition(t3, "P4", TransitionCondition.NotNull);
        grdT3.Activations.add(new Activation(t3, "P4", TransitionOperation.SendOverNetwork, "P5"));
        t3.GuardMappingList.add(grdT3);
        t3.Delay = 0;
        pn.Transitions.add(t3);

        pn.InputCompletionPlace = "P0";
        return pn;
    }

    public static void main(String[] args) throws FileNotFoundException {
        PetriNet pn = createNet();
        pn.SetInputFile(args.length > 0 ? args[0] : "D:\\PetriInputData\\ORC.txt");
        PetriNetWindow frame = new PetriNetWindow(false);
        frame.petriNet = pn;
        frame.setVisible(true);
    }
}
