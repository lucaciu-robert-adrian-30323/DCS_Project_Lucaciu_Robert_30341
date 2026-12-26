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
import DataOnly.TransferOperation;
import Enumerations.LogicConnector;
import Enumerations.TransitionCondition;
import Enumerations.TransitionOperation;

public class Supervisor {
    static final int PORT = 1082;

    public static PetriNet createNet() {
        //Main petri net declaration for Supervisor
        PetriNet pn = new PetriNet();
        pn.PetriNetName = "Supervisor";
        pn.NetworkPort = PORT;

        //Flow places
        DataFuzzy f1 = new DataFuzzy();
        f1.SetName("f1");
        pn.PlaceList.add(f1);

        DataFuzzy f2 = new DataFuzzy();
        f2.SetName("f2");
        pn.PlaceList.add(f2);

        DataFuzzy f3 = new DataFuzzy();
        f3.SetName("f3");
        pn.PlaceList.add(f3);

        DataFuzzy f4 = new DataFuzzy();
        f4.SetName("f4");
        pn.PlaceList.add(f4);

        //Integer places
        DataInteger d1 = new DataInteger();
        d1.SetName("d1");
        pn.PlaceList.add(d1);

        DataInteger d2 = new DataInteger();
        d2.SetName("d2");
        pn.PlaceList.add(d2);

        DataInteger d3 = new DataInteger();
        d3.SetName("d3");
        pn.PlaceList.add(d3);

        DataInteger d4 = new DataInteger();
        d4.SetName("d4");
        pn.PlaceList.add(d4);

        //Transfer places to Controller
        DataTransfer op1 = new DataTransfer();
        op1.SetName("op1");
        op1.Value = new TransferOperation("localhost", "1083", "d1");
        pn.PlaceList.add(op1);

        DataTransfer op2 = new DataTransfer();
        op2.SetName("op2");
        op2.Value = new TransferOperation("localhost", "1083", "d2");
        pn.PlaceList.add(op2);

        DataTransfer op3 = new DataTransfer();
        op3.SetName("op3");
        op3.Value = new TransferOperation("localhost", "1083", "d3");
        pn.PlaceList.add(op3);

        DataTransfer op4 = new DataTransfer();
        op4.SetName("op4");
        op4.Value = new TransferOperation("localhost", "1083", "d4");
        pn.PlaceList.add(op4);

        //Constant places
        DataFuzzy PL = new DataFuzzy();
        PL.SetName("PL");
        PL.SetValue(new Fuzzy(1.0F));
        pn.ConstantPlaceList.add(PL);

        DataInteger c8 = new DataInteger();
        c8.SetName("C8");
        c8.SetValue(8);
        pn.ConstantPlaceList.add(c8);

        DataInteger c6 = new DataInteger();
        c6.SetName("C6");
        c6.SetValue(6);
        pn.ConstantPlaceList.add(c6);

        DataInteger c4 = new DataInteger();
        c4.SetName("C4");
        c4.SetValue(4);
        pn.ConstantPlaceList.add(c4);

        DataInteger c5 = new DataInteger();
        c5.SetName("C5");
        c5.SetValue(5);
        pn.ConstantPlaceList.add(c5);

        DataInteger c2 = new DataInteger();
        c2.SetName("C2");
        c2.SetValue(2);
        pn.ConstantPlaceList.add(c2);

        //Transitions
        //T0 --------------------------------------------
        //T0 waits for all four flows. A flow equal to PL (1.0F) means a traffic jam.
        PetriTransition t0 = new PetriTransition(pn);
        t0.TransitionName = "T0";
        t0.InputPlaceName.add("f1");
        t0.InputPlaceName.add("f2");
        t0.InputPlaceName.add("f3");
        t0.InputPlaceName.add("f4");

        //Guard 1 - No traffic jam                      d1=5  d2=5  d3=5  d4=5
        Condition T0Ct1 = new Condition(t0, "f1", TransitionCondition.NotEqual, "PL");
        Condition T0Ct2 = new Condition(t0, "f2", TransitionCondition.NotEqual, "PL");
        Condition T0Ct3 = new Condition(t0, "f3", TransitionCondition.NotEqual, "PL");
        Condition T0Ct4 = new Condition(t0, "f4", TransitionCondition.NotEqual, "PL");
        T0Ct1.SetNextCondition(LogicConnector.AND, T0Ct2);
        T0Ct2.SetNextCondition(LogicConnector.AND, T0Ct3);
        T0Ct3.SetNextCondition(LogicConnector.AND, T0Ct4);

        GuardMapping grdT0_1 = new GuardMapping();
        grdT0_1.condition = T0Ct1;

        grdT0_1.Activations.add(new Activation(t0, "C5", TransitionOperation.Move, "d1"));
        grdT0_1.Activations.add(new Activation(t0, "C5", TransitionOperation.Move, "d2"));
        grdT0_1.Activations.add(new Activation(t0, "C5", TransitionOperation.Move, "d3"));
        grdT0_1.Activations.add(new Activation(t0, "C5", TransitionOperation.Move, "d4"));

        t0.GuardMappingList.add(grdT0_1);

        //Guard 2 - Traffic jam on lane 1               d1=8  d2=4  d3=4  d4=4
        Condition T0Ct5 = new Condition(t0, "f1", TransitionCondition.Equal, "PL");
        Condition T0Ct6 = new Condition(t0, "f2", TransitionCondition.NotEqual, "PL");
        Condition T0Ct7 = new Condition(t0, "f3", TransitionCondition.NotEqual, "PL");
        Condition T0Ct8 = new Condition(t0, "f4", TransitionCondition.NotEqual, "PL");
        T0Ct5.SetNextCondition(LogicConnector.AND, T0Ct6);
        T0Ct6.SetNextCondition(LogicConnector.AND, T0Ct7);
        T0Ct7.SetNextCondition(LogicConnector.AND, T0Ct8);

        GuardMapping grdT0_2 = new GuardMapping();
        grdT0_2.condition = T0Ct5;

        grdT0_2.Activations.add(new Activation(t0, "C8", TransitionOperation.Move, "d1"));
        grdT0_2.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d2"));
        grdT0_2.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d3"));
        grdT0_2.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d4"));

        t0.GuardMappingList.add(grdT0_2);

        //Guard 3 - Traffic jam on lane 2               d1=4  d2=8  d3=4  d4=4
        Condition T0Ct9 = new Condition(t0, "f1", TransitionCondition.NotEqual, "PL");
        Condition T0Ct10 = new Condition(t0, "f2", TransitionCondition.Equal, "PL");
        Condition T0Ct11 = new Condition(t0, "f3", TransitionCondition.NotEqual, "PL");
        Condition T0Ct12 = new Condition(t0, "f4", TransitionCondition.NotEqual, "PL");
        T0Ct9.SetNextCondition(LogicConnector.AND, T0Ct10);
        T0Ct10.SetNextCondition(LogicConnector.AND, T0Ct11);
        T0Ct11.SetNextCondition(LogicConnector.AND, T0Ct12);

        GuardMapping grdT0_3 = new GuardMapping();
        grdT0_3.condition = T0Ct9;

        grdT0_3.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d1"));
        grdT0_3.Activations.add(new Activation(t0, "C8", TransitionOperation.Move, "d2"));
        grdT0_3.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d3"));
        grdT0_3.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d4"));

        t0.GuardMappingList.add(grdT0_3);

        //Guard 4 - Traffic jam on lane 3               d1=4  d2=4  d3=8  d4=4
        Condition T0Ct13 = new Condition(t0, "f1", TransitionCondition.NotEqual, "PL");
        Condition T0Ct14 = new Condition(t0, "f2", TransitionCondition.NotEqual, "PL");
        Condition T0Ct15 = new Condition(t0, "f3", TransitionCondition.Equal, "PL");
        Condition T0Ct16 = new Condition(t0, "f4", TransitionCondition.NotEqual, "PL");
        T0Ct13.SetNextCondition(LogicConnector.AND, T0Ct14);
        T0Ct14.SetNextCondition(LogicConnector.AND, T0Ct15);
        T0Ct15.SetNextCondition(LogicConnector.AND, T0Ct16);

        GuardMapping grdT0_4 = new GuardMapping();
        grdT0_4.condition = T0Ct13;

        grdT0_4.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d1"));
        grdT0_4.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d2"));
        grdT0_4.Activations.add(new Activation(t0, "C8", TransitionOperation.Move, "d3"));
        grdT0_4.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d4"));

        t0.GuardMappingList.add(grdT0_4);

        //Guard 5 - Traffic jam on lane 4               d1=4  d2=4  d3=4  d4=8
        Condition T0Ct17 = new Condition(t0, "f1", TransitionCondition.NotEqual, "PL");
        Condition T0Ct18 = new Condition(t0, "f2", TransitionCondition.NotEqual, "PL");
        Condition T0Ct19 = new Condition(t0, "f3", TransitionCondition.NotEqual, "PL");
        Condition T0Ct20 = new Condition(t0, "f4", TransitionCondition.Equal, "PL");
        T0Ct17.SetNextCondition(LogicConnector.AND, T0Ct18);
        T0Ct18.SetNextCondition(LogicConnector.AND, T0Ct19);
        T0Ct19.SetNextCondition(LogicConnector.AND, T0Ct20);

        GuardMapping grdT0_5 = new GuardMapping();
        grdT0_5.condition = T0Ct17;

        grdT0_5.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d1"));
        grdT0_5.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d2"));
        grdT0_5.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d3"));
        grdT0_5.Activations.add(new Activation(t0, "C8", TransitionOperation.Move, "d4"));

        t0.GuardMappingList.add(grdT0_5);

        //Guard 6 - Traffic jam on lanes 1 and 2        d1=6  d2=6  d3=4  d4=4
        Condition T0Ct21 = new Condition(t0, "f1", TransitionCondition.Equal, "PL");
        Condition T0Ct22 = new Condition(t0, "f2", TransitionCondition.Equal, "PL");
        Condition T0Ct23 = new Condition(t0, "f3", TransitionCondition.NotEqual, "PL");
        Condition T0Ct24 = new Condition(t0, "f4", TransitionCondition.NotEqual, "PL");
        T0Ct21.SetNextCondition(LogicConnector.AND, T0Ct22);
        T0Ct22.SetNextCondition(LogicConnector.AND, T0Ct23);
        T0Ct23.SetNextCondition(LogicConnector.AND, T0Ct24);

        GuardMapping grdT0_6 = new GuardMapping();
        grdT0_6.condition = T0Ct21;

        grdT0_6.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d1"));
        grdT0_6.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d2"));
        grdT0_6.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d3"));
        grdT0_6.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d4"));

        t0.GuardMappingList.add(grdT0_6);

        //Guard 7 - Traffic jam on lanes 2 and 3        d1=4  d2=6  d3=6  d4=4
        Condition T0Ct25 = new Condition(t0, "f1", TransitionCondition.NotEqual, "PL");
        Condition T0Ct26 = new Condition(t0, "f2", TransitionCondition.Equal, "PL");
        Condition T0Ct27 = new Condition(t0, "f3", TransitionCondition.Equal, "PL");
        Condition T0Ct28 = new Condition(t0, "f4", TransitionCondition.NotEqual, "PL");
        T0Ct25.SetNextCondition(LogicConnector.AND, T0Ct26);
        T0Ct26.SetNextCondition(LogicConnector.AND, T0Ct27);
        T0Ct27.SetNextCondition(LogicConnector.AND, T0Ct28);

        GuardMapping grdT0_7 = new GuardMapping();
        grdT0_7.condition = T0Ct25;

        grdT0_7.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d1"));
        grdT0_7.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d2"));
        grdT0_7.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d3"));
        grdT0_7.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d4"));

        t0.GuardMappingList.add(grdT0_7);

        //Guard 8 - Traffic jam on lanes 3 and 4        d1=4  d2=4  d3=6  d4=6
        Condition T0Ct29 = new Condition(t0, "f1", TransitionCondition.NotEqual, "PL");
        Condition T0Ct30 = new Condition(t0, "f2", TransitionCondition.NotEqual, "PL");
        Condition T0Ct31 = new Condition(t0, "f3", TransitionCondition.Equal, "PL");
        Condition T0Ct32 = new Condition(t0, "f4", TransitionCondition.Equal, "PL");
        T0Ct29.SetNextCondition(LogicConnector.AND, T0Ct30);
        T0Ct30.SetNextCondition(LogicConnector.AND, T0Ct31);
        T0Ct31.SetNextCondition(LogicConnector.AND, T0Ct32);

        GuardMapping grdT0_8 = new GuardMapping();
        grdT0_8.condition = T0Ct29;

        grdT0_8.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d1"));
        grdT0_8.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d2"));
        grdT0_8.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d3"));
        grdT0_8.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d4"));

        t0.GuardMappingList.add(grdT0_8);

        //Guard 9 - Traffic jam on lanes 1 and 4        d1=6  d2=4  d3=4  d4=6
        Condition T0Ct33 = new Condition(t0, "f1", TransitionCondition.Equal, "PL");
        Condition T0Ct34 = new Condition(t0, "f2", TransitionCondition.NotEqual, "PL");
        Condition T0Ct35 = new Condition(t0, "f3", TransitionCondition.NotEqual, "PL");
        Condition T0Ct36 = new Condition(t0, "f4", TransitionCondition.Equal, "PL");
        T0Ct33.SetNextCondition(LogicConnector.AND, T0Ct34);
        T0Ct34.SetNextCondition(LogicConnector.AND, T0Ct35);
        T0Ct35.SetNextCondition(LogicConnector.AND, T0Ct36);

        GuardMapping grdT0_9 = new GuardMapping();
        grdT0_9.condition = T0Ct33;

        grdT0_9.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d1"));
        grdT0_9.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d2"));
        grdT0_9.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d3"));
        grdT0_9.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d4"));

        t0.GuardMappingList.add(grdT0_9);

        //Guard 10 - Traffic jam on lanes 2 and 4       d1=4  d2=6  d3=4  d4=6
        Condition T0Ct37 = new Condition(t0, "f1", TransitionCondition.NotEqual, "PL");
        Condition T0Ct38 = new Condition(t0, "f2", TransitionCondition.Equal, "PL");
        Condition T0Ct39 = new Condition(t0, "f3", TransitionCondition.NotEqual, "PL");
        Condition T0Ct40 = new Condition(t0, "f4", TransitionCondition.Equal, "PL");
        T0Ct37.SetNextCondition(LogicConnector.AND, T0Ct38);
        T0Ct38.SetNextCondition(LogicConnector.AND, T0Ct39);
        T0Ct39.SetNextCondition(LogicConnector.AND, T0Ct40);

        GuardMapping grdT0_10 = new GuardMapping();
        grdT0_10.condition = T0Ct37;

        grdT0_10.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d1"));
        grdT0_10.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d2"));
        grdT0_10.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d3"));
        grdT0_10.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d4"));

        t0.GuardMappingList.add(grdT0_10);

        //Guard 11 - Traffic jam on lanes 1 and 3       d1=6  d2=4  d3=6  d4=4
        Condition T0Ct41 = new Condition(t0, "f1", TransitionCondition.Equal, "PL");
        Condition T0Ct42 = new Condition(t0, "f2", TransitionCondition.NotEqual, "PL");
        Condition T0Ct43 = new Condition(t0, "f3", TransitionCondition.Equal, "PL");
        Condition T0Ct44 = new Condition(t0, "f4", TransitionCondition.NotEqual, "PL");
        T0Ct41.SetNextCondition(LogicConnector.AND, T0Ct42);
        T0Ct42.SetNextCondition(LogicConnector.AND, T0Ct43);
        T0Ct43.SetNextCondition(LogicConnector.AND, T0Ct44);

        GuardMapping grdT0_11 = new GuardMapping();
        grdT0_11.condition = T0Ct41;

        grdT0_11.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d1"));
        grdT0_11.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d2"));
        grdT0_11.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d3"));
        grdT0_11.Activations.add(new Activation(t0, "C4", TransitionOperation.Move, "d4"));

        t0.GuardMappingList.add(grdT0_11);

        //Guard 12 - Traffic jam on lanes 1, 2 and 3    d1=6  d2=6  d3=6  d4=2
        Condition T0Ct45 = new Condition(t0, "f1", TransitionCondition.Equal, "PL");
        Condition T0Ct46 = new Condition(t0, "f2", TransitionCondition.Equal, "PL");
        Condition T0Ct47 = new Condition(t0, "f3", TransitionCondition.Equal, "PL");
        Condition T0Ct48 = new Condition(t0, "f4", TransitionCondition.NotEqual, "PL");
        T0Ct45.SetNextCondition(LogicConnector.AND, T0Ct46);
        T0Ct46.SetNextCondition(LogicConnector.AND, T0Ct47);
        T0Ct47.SetNextCondition(LogicConnector.AND, T0Ct48);

        GuardMapping grdT0_12 = new GuardMapping();
        grdT0_12.condition = T0Ct45;

        grdT0_12.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d1"));
        grdT0_12.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d2"));
        grdT0_12.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d3"));
        grdT0_12.Activations.add(new Activation(t0, "C2", TransitionOperation.Move, "d4"));

        t0.GuardMappingList.add(grdT0_12);

        //Guard 13 - Traffic jam on lanes 1, 2 and 4    d1=6  d2=6  d3=2  d4=6
        Condition T0Ct49 = new Condition(t0, "f1", TransitionCondition.Equal, "PL");
        Condition T0Ct50 = new Condition(t0, "f2", TransitionCondition.Equal, "PL");
        Condition T0Ct51 = new Condition(t0, "f3", TransitionCondition.NotEqual, "PL");
        Condition T0Ct52 = new Condition(t0, "f4", TransitionCondition.Equal, "PL");
        T0Ct49.SetNextCondition(LogicConnector.AND, T0Ct50);
        T0Ct50.SetNextCondition(LogicConnector.AND, T0Ct51);
        T0Ct51.SetNextCondition(LogicConnector.AND, T0Ct52);

        GuardMapping grdT0_13 = new GuardMapping();
        grdT0_13.condition = T0Ct49;

        grdT0_13.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d1"));
        grdT0_13.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d2"));
        grdT0_13.Activations.add(new Activation(t0, "C2", TransitionOperation.Move, "d3"));
        grdT0_13.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d4"));

        t0.GuardMappingList.add(grdT0_13);

        //Guard 14 - Traffic jam on lanes 1, 3 and 4    d1=6  d2=2  d3=6  d4=6
        Condition T0Ct53 = new Condition(t0, "f1", TransitionCondition.Equal, "PL");
        Condition T0Ct54 = new Condition(t0, "f2", TransitionCondition.NotEqual, "PL");
        Condition T0Ct55 = new Condition(t0, "f3", TransitionCondition.Equal, "PL");
        Condition T0Ct56 = new Condition(t0, "f4", TransitionCondition.Equal, "PL");
        T0Ct53.SetNextCondition(LogicConnector.AND, T0Ct54);
        T0Ct54.SetNextCondition(LogicConnector.AND, T0Ct55);
        T0Ct55.SetNextCondition(LogicConnector.AND, T0Ct56);

        GuardMapping grdT0_14 = new GuardMapping();
        grdT0_14.condition = T0Ct53;

        grdT0_14.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d1"));
        grdT0_14.Activations.add(new Activation(t0, "C2", TransitionOperation.Move, "d2"));
        grdT0_14.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d3"));
        grdT0_14.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d4"));

        t0.GuardMappingList.add(grdT0_14);

        //Guard 15 - Traffic jam on lanes 2, 3 and 4    d1=2  d2=6  d3=6  d4=6
        Condition T0Ct57 = new Condition(t0, "f1", TransitionCondition.NotEqual, "PL");
        Condition T0Ct58 = new Condition(t0, "f2", TransitionCondition.Equal, "PL");
        Condition T0Ct59 = new Condition(t0, "f3", TransitionCondition.Equal, "PL");
        Condition T0Ct60 = new Condition(t0, "f4", TransitionCondition.Equal, "PL");
        T0Ct57.SetNextCondition(LogicConnector.AND, T0Ct58);
        T0Ct58.SetNextCondition(LogicConnector.AND, T0Ct59);
        T0Ct59.SetNextCondition(LogicConnector.AND, T0Ct60);

        GuardMapping grdT0_15 = new GuardMapping();
        grdT0_15.condition = T0Ct57;

        grdT0_15.Activations.add(new Activation(t0, "C2", TransitionOperation.Move, "d1"));
        grdT0_15.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d2"));
        grdT0_15.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d3"));
        grdT0_15.Activations.add(new Activation(t0, "C6", TransitionOperation.Move, "d4"));

        t0.GuardMappingList.add(grdT0_15);

        //Guard 16 - Traffic jam on all lanes           d1=5  d2=5  d3=5  d4=5
        Condition T0Ct61 = new Condition(t0, "f1", TransitionCondition.Equal, "PL");
        Condition T0Ct62 = new Condition(t0, "f2", TransitionCondition.Equal, "PL");
        Condition T0Ct63 = new Condition(t0, "f3", TransitionCondition.Equal, "PL");
        Condition T0Ct64 = new Condition(t0, "f4", TransitionCondition.Equal, "PL");
        T0Ct61.SetNextCondition(LogicConnector.AND, T0Ct62);
        T0Ct62.SetNextCondition(LogicConnector.AND, T0Ct63);
        T0Ct63.SetNextCondition(LogicConnector.AND, T0Ct64);

        GuardMapping grdT0_16 = new GuardMapping();
        grdT0_16.condition = T0Ct61;

        grdT0_16.Activations.add(new Activation(t0, "C5", TransitionOperation.Move, "d1"));
        grdT0_16.Activations.add(new Activation(t0, "C5", TransitionOperation.Move, "d2"));
        grdT0_16.Activations.add(new Activation(t0, "C5", TransitionOperation.Move, "d3"));
        grdT0_16.Activations.add(new Activation(t0, "C5", TransitionOperation.Move, "d4"));

        t0.GuardMappingList.add(grdT0_16);

        t0.Delay = 0;
        pn.Transitions.add(t0);

        //T1 --------------------------------------------
        PetriTransition t1 = new PetriTransition(pn);
        t1.TransitionName = "T1";
        t1.InputPlaceName.add("d1");

        Condition T1Ct1 = new Condition(t1, "d1", TransitionCondition.NotNull);
        GuardMapping grdT1 = new GuardMapping();
        grdT1.condition = T1Ct1;

        grdT1.Activations.add(new Activation(t1, "d1", TransitionOperation.SendOverNetwork, "op1"));

        t1.GuardMappingList.add(grdT1);
        t1.Delay = 0;
        pn.Transitions.add(t1);

        //T2 --------------------------------------------
        PetriTransition t2 = new PetriTransition(pn);
        t2.TransitionName = "T2";
        t2.InputPlaceName.add("d2");

        Condition T2Ct1 = new Condition(t2, "d2", TransitionCondition.NotNull);
        GuardMapping grdT2 = new GuardMapping();
        grdT2.condition = T2Ct1;

        grdT2.Activations.add(new Activation(t2, "d2", TransitionOperation.SendOverNetwork, "op2"));

        t2.GuardMappingList.add(grdT2);
        t2.Delay = 0;
        pn.Transitions.add(t2);

        //T3 --------------------------------------------
        PetriTransition t3 = new PetriTransition(pn);
        t3.TransitionName = "T3";
        t3.InputPlaceName.add("d3");

        Condition T3Ct1 = new Condition(t3, "d3", TransitionCondition.NotNull);
        GuardMapping grdT3 = new GuardMapping();
        grdT3.condition = T3Ct1;

        grdT3.Activations.add(new Activation(t3, "d3", TransitionOperation.SendOverNetwork, "op3"));

        t3.GuardMappingList.add(grdT3);
        t3.Delay = 0;
        pn.Transitions.add(t3);

        //T4 --------------------------------------------
        PetriTransition t4 = new PetriTransition(pn);
        t4.TransitionName = "T4";
        t4.InputPlaceName.add("d4");

        Condition T4Ct1 = new Condition(t4, "d4", TransitionCondition.NotNull);
        GuardMapping grdT4 = new GuardMapping();
        grdT4.condition = T4Ct1;

        grdT4.Activations.add(new Activation(t4, "d4", TransitionOperation.SendOverNetwork, "op4"));

        t4.GuardMappingList.add(grdT4);
        t4.Delay = 0;
        pn.Transitions.add(t4);

        pn.Delay = 1000;
        return pn;
    }

    public static void main(String[] args) {
        PetriNetWindow frame = new PetriNetWindow(false);
        frame.petriNet = createNet();
        frame.setVisible(true);
    }
}
