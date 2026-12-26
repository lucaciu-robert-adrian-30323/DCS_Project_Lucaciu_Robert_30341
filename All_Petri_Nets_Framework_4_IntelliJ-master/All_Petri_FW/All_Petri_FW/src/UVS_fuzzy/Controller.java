package UVS_fuzzy;

import Components.Activation;
import Components.Condition;
import Components.GuardMapping;
import Components.PetriNet;
import Components.PetriNetWindow;
import Components.PetriTransition;
import DataObjects.DataFuzzy;
import DataObjects.DataInteger;
import DataObjects.DataTransfer;
import DataOnly.Fuzzy;
import DataOnly.PlaceNameWithWeight;
import DataOnly.TransferOperation;
import Enumerations.LogicConnector;
import Enumerations.TransitionCondition;
import Enumerations.TransitionOperation;

import java.util.ArrayList;

public class Controller {
    public static PetriNet createNet() {
        //Main petri net declaration for Controller
        PetriNet pn = new PetriNet();
        pn.PetriNetName = "Controller";
        pn.NetworkPort = 1083;

        //InitPlace
        DataFuzzy ini = new DataFuzzy();
        ini.SetName("ini");
        ini.SetValue(new Fuzzy(-1.0F));
        pn.PlaceList.add(ini);

        //Traffic light states
        DataFuzzy r1r2r3r4 = new DataFuzzy();
        r1r2r3r4.SetName("r1r2r3r4");
        r1r2r3r4.SetValue(new Fuzzy(0.0F));
        pn.PlaceList.add(r1r2r3r4);

        DataFuzzy g1r2r3r4 = new DataFuzzy();
        g1r2r3r4.SetName("g1r2r3r4");
        pn.PlaceList.add(g1r2r3r4);

        DataFuzzy y1r2r3r4 = new DataFuzzy();
        y1r2r3r4.SetName("y1r2r3r4");
        pn.PlaceList.add(y1r2r3r4);

        DataFuzzy r1g2r3r4 = new DataFuzzy();
        r1g2r3r4.SetName("r1g2r3r4");
        pn.PlaceList.add(r1g2r3r4);

        DataFuzzy r1y2r3r4 = new DataFuzzy();
        r1y2r3r4.SetName("r1y2r3r4");
        pn.PlaceList.add(r1y2r3r4);

        DataFuzzy r1r2g3r4 = new DataFuzzy();
        r1r2g3r4.SetName("r1r2g3r4");
        pn.PlaceList.add(r1r2g3r4);

        DataFuzzy r1r2y3r4 = new DataFuzzy();
        r1r2y3r4.SetName("r1r2y3r4");
        pn.PlaceList.add(r1r2y3r4);

        DataFuzzy r1r2r3g4 = new DataFuzzy();
        r1r2r3g4.SetName("r1r2r3g4");
        pn.PlaceList.add(r1r2r3g4);

        DataFuzzy r1r2r3y4 = new DataFuzzy();
        r1r2r3y4.SetName("r1r2r3y4");
        pn.PlaceList.add(r1r2r3y4);

        //Transfer places
        DataTransfer P_TL1 = new DataTransfer();
        P_TL1.SetName("P_TL1");
        P_TL1.Value = new TransferOperation("localhost", "1084", "P_TL1");
        pn.PlaceList.add(P_TL1);

        DataTransfer P_TL2 = new DataTransfer();
        P_TL2.SetName("P_TL2");
        P_TL2.Value = new TransferOperation("localhost", "1085", "P_TL2");
        pn.PlaceList.add(P_TL2);

        DataTransfer P_TL3 = new DataTransfer();
        P_TL3.SetName("P_TL3");
        P_TL3.Value = new TransferOperation("localhost", "1086", "P_TL3");
        pn.PlaceList.add(P_TL3);

        DataTransfer P_TL4 = new DataTransfer();
        P_TL4.SetName("P_TL4");
        P_TL4.Value = new TransferOperation("localhost", "1087", "P_TL4");
        pn.PlaceList.add(P_TL4);

        //Color places
        DataFuzzy red = new DataFuzzy();
        red.SetName("Red");
        red.SetValue(new Fuzzy(-1.0F));
        pn.ConstantPlaceList.add(red);

        DataFuzzy yellow = new DataFuzzy();
        yellow.SetName("Yellow");
        yellow.SetValue(new Fuzzy(1.0F));
        pn.ConstantPlaceList.add(yellow);

        DataFuzzy green = new DataFuzzy();
        green.SetName("Green");
        green.SetValue(new Fuzzy(0.0F));
        pn.ConstantPlaceList.add(green);

        //Integer Places
        DataInteger d1 = new DataInteger();
        d1.SetName("d1");
        d1.SetValue(5);
        pn.PlaceList.add(d1);

        DataInteger d2 = new DataInteger();
        d2.SetName("d2");
        d2.SetValue(5);
        pn.PlaceList.add(d2);

        DataInteger d3 = new DataInteger();
        d3.SetName("d3");
        d3.SetValue(5);
        pn.PlaceList.add(d3);

        DataInteger d4 = new DataInteger();
        d4.SetName("d4");
        d4.SetValue(5);
        pn.PlaceList.add(d4);

        //Transitions
        //Tini --------------------------------------------
        PetriTransition tini = new PetriTransition(pn);
        tini.TransitionName = "Tini";
        tini.InputPlaceName.add("ini");

        Condition TiniCt1 = new Condition(tini, "ini", TransitionCondition.NotNull);
        GuardMapping grdTini = new GuardMapping();
        grdTini.condition = TiniCt1;

        grdTini.Activations.add(new Activation(tini, "Red", TransitionOperation.SendOverNetwork, "P_TL1"));
        grdTini.Activations.add(new Activation(tini, "Red", TransitionOperation.SendOverNetwork, "P_TL2"));
        grdTini.Activations.add(new Activation(tini, "Red", TransitionOperation.SendOverNetwork, "P_TL3"));
        grdTini.Activations.add(new Activation(tini, "Red", TransitionOperation.SendOverNetwork, "P_TL4"));

        tini.GuardMappingList.add(grdTini);
        tini.Delay = 0;
        pn.Transitions.add(tini);

        //T1 --------------------------------------------
        PetriTransition t1 = new PetriTransition(pn);
        t1.TransitionName = "T1";
        t1.InputPlaceName.add("r1r2r3r4");

        Condition T1Ct1 = new Condition(t1, "r1r2r3r4", TransitionCondition.NotNull);
        GuardMapping grdT1 = new GuardMapping();
        grdT1.condition = T1Ct1;

        ArrayList<PlaceNameWithWeight> inputT1 = new ArrayList<>();
        inputT1.add(new PlaceNameWithWeight("r1r2r3r4", 1F));
        ArrayList<String> outputT1 = new ArrayList<>();
        outputT1.add("g1r2r3r4");

        grdT1.Activations.add(new Activation(t1, FLRS_Library.flrsMove, inputT1, TransitionOperation.FLRS, outputT1));
        grdT1.Activations.add(new Activation(t1, "Green", TransitionOperation.SendOverNetwork, "P_TL1"));

        t1.GuardMappingList.add(grdT1);
        t1.Delay = 5;
        pn.Transitions.add(t1);

        //T2 --------------------------------------------
        PetriTransition t2 = new GreenToYellowTransition(pn, "d1");
        t2.TransitionName = "T2";
        t2.InputPlaceName.add("g1r2r3r4");
        t2.InputPlaceName.add("d1");

        Condition T2Ct1 = new Condition(t2, "g1r2r3r4", TransitionCondition.NotNull);
        Condition T2Ct2 = new Condition(t2, "d1", TransitionCondition.NotNull);
        T2Ct1.SetNextCondition(LogicConnector.AND, T2Ct2);

        GuardMapping grdT2 = new GuardMapping();
        grdT2.condition = T2Ct1;

        ArrayList<PlaceNameWithWeight> inputT2 = new ArrayList<>();
        inputT2.add(new PlaceNameWithWeight("g1r2r3r4", 1F));
        ArrayList<String> outputT2 = new ArrayList<>();
        outputT2.add("y1r2r3r4");

        grdT2.Activations.add(new Activation(t2, FLRS_Library.flrsMove, inputT2, TransitionOperation.FLRS, outputT2));
        grdT2.Activations.add(new Activation(t2, "Yellow", TransitionOperation.SendOverNetwork, "P_TL1"));
        grdT2.Activations.add(new Activation(t2, "d1", TransitionOperation.Move, "d1"));
        grdT2.Activations.add(new Activation(t2, "d1", TransitionOperation.DynamicDelay, ""));

        t2.GuardMappingList.add(grdT2);
        pn.Transitions.add(t2);

        //T3 --------------------------------------------
        PetriTransition t3 = new PetriTransition(pn);
        t3.TransitionName = "T3";
        t3.InputPlaceName.add("y1r2r3r4");

        Condition T3Ct1 = new Condition(t3, "y1r2r3r4", TransitionCondition.NotNull);

        GuardMapping grdT3 = new GuardMapping();
        grdT3.condition = T3Ct1;

        ArrayList<PlaceNameWithWeight> inputT3 = new ArrayList<>();
        inputT3.add(new PlaceNameWithWeight("y1r2r3r4", 1F));
        ArrayList<String> outputT3 = new ArrayList<>();
        outputT3.add("r1g2r3r4");

        grdT3.Activations.add(new Activation(t3, FLRS_Library.flrsMove, inputT3, TransitionOperation.FLRS, outputT3));
        grdT3.Activations.add(new Activation(t3, "Red", TransitionOperation.SendOverNetwork, "P_TL1"));
        grdT3.Activations.add(new Activation(t3, "Green", TransitionOperation.SendOverNetwork, "P_TL2"));

        t3.GuardMappingList.add(grdT3);
        t3.Delay = 5;
        pn.Transitions.add(t3);

        //T4 --------------------------------------------
        PetriTransition t4 = new GreenToYellowTransition(pn, "d2");
        t4.TransitionName = "T4";
        t4.InputPlaceName.add("r1g2r3r4");
        t4.InputPlaceName.add("d2");

        Condition T4Ct1 = new Condition(t4, "r1g2r3r4", TransitionCondition.NotNull);
        Condition T4Ct2 = new Condition(t4, "d2", TransitionCondition.NotNull);
        T4Ct1.SetNextCondition(LogicConnector.AND, T4Ct2);

        GuardMapping grdT4 = new GuardMapping();
        grdT4.condition = T4Ct1;

        ArrayList<PlaceNameWithWeight> inputT4 = new ArrayList<>();
        inputT4.add(new PlaceNameWithWeight("r1g2r3r4", 1F));
        ArrayList<String> outputT4 = new ArrayList<>();
        outputT4.add("r1y2r3r4");

        grdT4.Activations.add(new Activation(t4, FLRS_Library.flrsMove, inputT4, TransitionOperation.FLRS, outputT4));
        grdT4.Activations.add(new Activation(t4, "Yellow", TransitionOperation.SendOverNetwork, "P_TL2"));
        grdT4.Activations.add(new Activation(t4, "d2", TransitionOperation.Move, "d2"));
        grdT4.Activations.add(new Activation(t4, "d2", TransitionOperation.DynamicDelay, ""));

        t4.GuardMappingList.add(grdT4);
        pn.Transitions.add(t4);

        //T5 --------------------------------------------
        PetriTransition t5 = new PetriTransition(pn);
        t5.TransitionName = "T5";
        t5.InputPlaceName.add("r1y2r3r4");

        Condition T5Ct1 = new Condition(t5, "r1y2r3r4", TransitionCondition.NotNull);

        GuardMapping grdT5 = new GuardMapping();
        grdT5.condition = T5Ct1;

        ArrayList<PlaceNameWithWeight> inputT5 = new ArrayList<>();
        inputT5.add(new PlaceNameWithWeight("r1y2r3r4", 1F));
        ArrayList<String> outputT5 = new ArrayList<>();
        outputT5.add("r1r2g3r4");

        grdT5.Activations.add(new Activation(t5, FLRS_Library.flrsMove, inputT5, TransitionOperation.FLRS, outputT5));
        grdT5.Activations.add(new Activation(t5, "Red", TransitionOperation.SendOverNetwork, "P_TL2"));
        grdT5.Activations.add(new Activation(t5, "Green", TransitionOperation.SendOverNetwork, "P_TL3"));

        t5.GuardMappingList.add(grdT5);
        t5.Delay = 5;
        pn.Transitions.add(t5);

        //T6 --------------------------------------------
        PetriTransition t6 = new GreenToYellowTransition(pn, "d3");
        t6.TransitionName = "T6";
        t6.InputPlaceName.add("r1r2g3r4");
        t6.InputPlaceName.add("d3");

        Condition T6Ct1 = new Condition(t6, "r1r2g3r4", TransitionCondition.NotNull);
        Condition T6Ct2 = new Condition(t6, "d3", TransitionCondition.NotNull);
        T6Ct1.SetNextCondition(LogicConnector.AND, T6Ct2);

        GuardMapping grdT6 = new GuardMapping();
        grdT6.condition = T6Ct1;

        ArrayList<PlaceNameWithWeight> inputT6 = new ArrayList<>();
        inputT6.add(new PlaceNameWithWeight("r1r2g3r4", 1F));
        ArrayList<String> outputT6 = new ArrayList<>();
        outputT6.add("r1r2y3r4");

        grdT6.Activations.add(new Activation(t6, FLRS_Library.flrsMove, inputT6, TransitionOperation.FLRS, outputT6));
        grdT6.Activations.add(new Activation(t6, "Yellow", TransitionOperation.SendOverNetwork, "P_TL3"));
        grdT6.Activations.add(new Activation(t6, "d3", TransitionOperation.Move, "d3"));
        grdT6.Activations.add(new Activation(t6, "d3", TransitionOperation.DynamicDelay, ""));

        t6.GuardMappingList.add(grdT6);
        pn.Transitions.add(t6);

        //T7 --------------------------------------------
        PetriTransition t7 = new PetriTransition(pn);
        t7.TransitionName = "T7";
        t7.InputPlaceName.add("r1r2y3r4");

        Condition T7Ct1 = new Condition(t7, "r1r2y3r4", TransitionCondition.NotNull);

        GuardMapping grdT7 = new GuardMapping();
        grdT7.condition = T7Ct1;

        ArrayList<PlaceNameWithWeight> inputT7 = new ArrayList<>();
        inputT7.add(new PlaceNameWithWeight("r1r2y3r4", 1F));
        ArrayList<String> outputT7 = new ArrayList<>();
        outputT7.add("r1r2r3g4");

        grdT7.Activations.add(new Activation(t7, FLRS_Library.flrsMove, inputT7, TransitionOperation.FLRS, outputT7));
        grdT7.Activations.add(new Activation(t7, "Red", TransitionOperation.SendOverNetwork, "P_TL3"));
        grdT7.Activations.add(new Activation(t7, "Green", TransitionOperation.SendOverNetwork, "P_TL4"));

        t7.GuardMappingList.add(grdT7);
        t7.Delay = 5;
        pn.Transitions.add(t7);

        //T8 --------------------------------------------
        PetriTransition t8 = new GreenToYellowTransition(pn, "d4");
        t8.TransitionName = "T8";
        t8.InputPlaceName.add("r1r2r3g4");
        t8.InputPlaceName.add("d4");

        Condition T8Ct1 = new Condition(t8, "r1r2r3g4", TransitionCondition.NotNull);
        Condition T8Ct2 = new Condition(t8, "d4", TransitionCondition.NotNull);
        T8Ct1.SetNextCondition(LogicConnector.AND, T8Ct2);

        GuardMapping grdT8 = new GuardMapping();
        grdT8.condition = T8Ct1;

        ArrayList<PlaceNameWithWeight> inputT8 = new ArrayList<>();
        inputT8.add(new PlaceNameWithWeight("r1r2r3g4", 1F));
        ArrayList<String> outputT8 = new ArrayList<>();
        outputT8.add("r1r2r3y4");

        grdT8.Activations.add(new Activation(t8, FLRS_Library.flrsMove, inputT8, TransitionOperation.FLRS, outputT8));
        grdT8.Activations.add(new Activation(t8, "Yellow", TransitionOperation.SendOverNetwork, "P_TL4"));
        grdT8.Activations.add(new Activation(t8, "d4", TransitionOperation.Move, "d4"));
        grdT8.Activations.add(new Activation(t8, "d4", TransitionOperation.DynamicDelay, ""));

        t8.GuardMappingList.add(grdT8);
        pn.Transitions.add(t8);

        //T9 --------------------------------------------
        PetriTransition t9 = new PetriTransition(pn);
        t9.TransitionName = "T9";
        t9.InputPlaceName.add("r1r2r3y4");

        Condition T9Ct1 = new Condition(t9, "r1r2r3y4", TransitionCondition.NotNull);

        GuardMapping grdT9 = new GuardMapping();
        grdT9.condition = T9Ct1;

        ArrayList<PlaceNameWithWeight> inputT9 = new ArrayList<>();
        inputT9.add(new PlaceNameWithWeight("r1r2r3y4", 1F));
        ArrayList<String> outputT9 = new ArrayList<>();
        outputT9.add("r1r2r3r4");

        grdT9.Activations.add(new Activation(t9, FLRS_Library.flrsMove, inputT9, TransitionOperation.FLRS, outputT9));
        grdT9.Activations.add(new Activation(t9, "Red", TransitionOperation.SendOverNetwork, "P_TL4"));

        t9.GuardMappingList.add(grdT9);
        t9.Delay = 5;
        pn.Transitions.add(t9);

        pn.Delay = 3000;
        return pn;
    }

    public static void main(String[] args) {
        PetriNetWindow frame = new PetriNetWindow(false);
        frame.petriNet = createNet();
        frame.setVisible(true);
    }

    private static final class GreenToYellowTransition extends PetriTransition {
        private static final long serialVersionUID = 1L;

        private final Activation dynamicDelay;

        GreenToYellowTransition(PetriNet net, String delayPlace) {
            super(net);
            Delay = 5;
            dynamicDelay = new Activation(this, delayPlace, TransitionOperation.DynamicDelay, "");
        }

        @Override
        public void BookTokens() throws CloneNotSupportedException {
            super.BookTokens();
            // The scheduler reads Delay immediately after booking the input tokens.
            dynamicDelay.Activate();
            Delay = Math.max(0, Delay);
        }
    }
}
