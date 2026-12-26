package UVS_fuzzy;

import java.util.ArrayList;
import Components.*;
import DataObjects.*;
import DataOnly.*;
import Enumerations.*;

/**
 * Sensul giratoriu din schema 2 a Proiectului 3.
 * Intrare din Exit Lane 2: Lane2.P_Ext2 --TCP, port 1088--> P_i1.
 * Retur spre banda 2: E3 -> t7 -> P_out3 --TCP, port 1085--> Lane2.P_R.
 * Aleea ST are legatura separata cu Lane2.P_st, prin clasa AlleyST.
 */
public class Roundabout {
    public static PetriNet createNet() {
        PetriNet pn = new PetriNet();
        pn.PetriNetName = "Roundabout - Project 3";
        pn.NetworkPort = 1088;
        pn.Delay = 1000;
        // Cele trei ramuri de intrare: P_iN -> tN [FLRS Move] -> LN.
        // P_i1 porneste gol: asteapta jetonul trimis de Exit Lane 2.
        // P_i2=0.2 si P_i3=0.3 sunt doar loturi demonstrative ale celorlalte intrari.
        for (int i = 1; i <= 3; i++) {
            addPlace(pn, "P_i" + i, i == 1 ? null : new Fuzzy(i == 2 ? 0.2F : 0.3F));
            addPlace(pn, "L" + i, null);
            addPlace(pn, "E" + i, null);
            // P_out1/2 sunt iesiri finale DataFuzzy; P_out3 va fi DataTransfer.
            if (i != 3) addPlace(pn, "P_out" + i, null);
            addRule(pn, "t" + i, FLRS_Library.flrsMove,
                    new String[]{"P_i" + i}, "L" + i);
        }
        // Combinarea celor trei fluxuri din desen se face in doi pasi:
        // (L1 FLRS+ L2) -> L1L2, apoi (L1L2 FLRS+ L3) -> L1L2L3.
        // Frameworkul implementeaza FLRS cu maximum doua intrari per activare.
        // Fiecare adunare asteapta si consuma ambele jetoane de intrare.
        addPlace(pn, "L1L2", null);
        addPlace(pn, "L1L2L3", null);
        addRule(pn, "t4", FLRS_Library.flrsAdd, new String[]{"L1", "L2"}, "L1L2");
        addRule(pn, "t4_merge3", FLRS_Library.flrsAdd,
                new String[]{"L1L2", "L3"}, "L1L2L3");

        // t_s produce simultan E1, E2 si E3, fiecare = L1L2L3 * 0.33.
        // c033 ramane in ConstantPlaceList si nu este consumata de tranzitie.
        // Pastram exact 0.33 din schema (cele trei ponderi insumeaza 0.99).
        DataFuzzy share = new DataFuzzy();
        share.SetName("c033");
        share.SetValue(new Fuzzy(0.33F));
        pn.ConstantPlaceList.add(share);
        PetriTransition split = new PetriTransition(pn);
        split.TransitionName = "t_s";
        split.InputPlaceName.add("L1L2L3");
        GuardMapping splitGuard = new GuardMapping();
        splitGuard.condition = new Condition(split, "L1L2L3", TransitionCondition.NotNull);
        for (int i = 1; i <= 3; i++) {
            ArrayList<PlaceNameWithWeight> inputs = new ArrayList<>();
            inputs.add(new PlaceNameWithWeight("L1L2L3", 1.0F));
            inputs.add(new PlaceNameWithWeight("c033", 1.0F));
            splitGuard.Activations.add(new Activation(inputs,
                    TransitionOperation.Prod_Fuzzy, "E" + i, split));
        }
        split.GuardMappingList.add(splitGuard);
        split.Delay = 0;
        pn.Transitions.add(split);
        // Primele doua iesiri raman locale, conform schemei: E1/E2 -> P_out1/2.
        addRule(pn, "t5", FLRS_Library.flrsMove, new String[]{"E1"}, "P_out1");
        addRule(pn, "t6", FLRS_Library.flrsMove, new String[]{"E2"}, "P_out2");
        // A treia iesire inchide bucla: E3 -> t7 -> P_out3 -> Lane2.P_R.
        // TransferOperation precizeaza portul receptorului si numele place-ului tinta.
        // SendOverNetwork trimite jetonul E3; P_out3 pastreaza configuratia TCP.
        DataTransfer out = new DataTransfer();
        out.SetName("P_out3");
        out.Value = new TransferOperation("localhost", "1085", "P_R");
        pn.PlaceList.add(out);
        PetriTransition send = new PetriTransition(pn);
        send.TransitionName = "t7";
        send.InputPlaceName.add("E3");
        GuardMapping sendGuard = new GuardMapping();
        sendGuard.condition = new Condition(send, "E3", TransitionCondition.NotNull);
        sendGuard.Activations.add(new Activation(send, "E3",
                TransitionOperation.SendOverNetwork, "P_out3"));
        send.GuardMappingList.add(sendGuard);
        send.Delay = 0;
        pn.Transitions.add(send);
        return pn;
    }

    private static void addPlace(PetriNet pn, String name, Fuzzy value) {
        DataFuzzy place = new DataFuzzy();
        place.SetName(name);
        place.SetValue(value);
        pn.PlaceList.add(place);
    }

    // Construieste un arc de intrare pentru fiecare sursa si conditii NotNull
    // legate cu AND. InputPlaceName rezerva/consuma sursele la executie;
    // activarea FLRS aplica regula si depune rezultatul in place-ul target.
    private static void addRule(PetriNet pn, String name, FLRS rules, String[] sources, String target) {
        PetriTransition t = new PetriTransition(pn);
        t.TransitionName = name;
        ArrayList<PlaceNameWithWeight> inputs = new ArrayList<>();
        Condition first = null, last = null;
        for (String source : sources) {
            t.InputPlaceName.add(source);
            inputs.add(new PlaceNameWithWeight(source, 1.0F));
            Condition condition = new Condition(t, source, TransitionCondition.NotNull);
            if (first == null) first = condition;
            else last.SetNextCondition(LogicConnector.AND, condition);
            last = condition;
        }
        ArrayList<String> outputs = new ArrayList<>();
        outputs.add(target);
        GuardMapping guard = new GuardMapping();
        guard.condition = first;
        guard.Activations.add(new Activation(t, rules, inputs, TransitionOperation.FLRS, outputs));
        t.GuardMappingList.add(guard);
        t.Delay = 0;
        pn.Transitions.add(t);
    }

    public static void main(String[] args) {
        PetriNetWindow frame = new PetriNetWindow(false);
        frame.petriNet = createNet();
        frame.setVisible(true);
    }
}
