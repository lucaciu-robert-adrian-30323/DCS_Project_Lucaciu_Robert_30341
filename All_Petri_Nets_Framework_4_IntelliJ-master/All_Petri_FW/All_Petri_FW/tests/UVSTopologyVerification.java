import Components.*;
import DataObjects.*;
import DataOnly.*;
import Enumerations.*;
import Interfaces.PetriObject;
import UVS_fuzzy.*;
import java.util.*;

/** Structural audit of the UVS topology without sockets or GUI. */
public class UVSTopologyVerification extends UVSFuzzyVerification {
    static Set<String> names(String... values) {
        return new HashSet<>(Arrays.asList(values));
    }
    static void rule(PetriNet net, String transitionName, FLRS flrs, String output, String... inputs) {
        PetriTransition t = transition(net, transitionName);
        check(new HashSet<>(t.InputPlaceName).equals(names(inputs)), "Wrong arcs: " + transitionName);
        check(t.GuardMappingList.size() == 1, "Unexpected guards: " + transitionName);
        List<Activation> actions = t.GuardMappingList.get(0).Activations;
        int count = transitionName.matches("t_send[1-4]") ? 2 : 1;
        check(actions.size() == count, "Unexpected actions: " + transitionName);
        Activation a = actions.get(0);
        check(a.Operation == TransitionOperation.FLRS && a.Flrs == flrs, "Wrong rule: " + transitionName);
        check(a.OutputPlaceNames.equals(Arrays.asList(output)), "Wrong output: " + transitionName);
        Set<String> sources = new HashSet<>();
        for (PlaceNameWithWeight p : a.InputPlaceNamesWithWeight) {
            sources.add(p.PlaceName); near(p.Weight, 1F);
        }
        check(sources.equals(names(inputs)), "Wrong rule sources: " + transitionName);
    }
    static void audit(PetriNet net) {
        Set<String> all = new HashSet<>(), constants = new HashSet<>(), transitions = new HashSet<>();
        for (PetriObject p : net.PlaceList) check(all.add(p.GetName()), "Duplicate place: " + p.GetName());
        for (PetriObject p : net.ConstantPlaceList) {
            check(all.add(p.GetName()), "Duplicate constant: " + p.GetName());
            constants.add(p.GetName());
        }
        for (PetriTransition t : net.Transitions) {
            check(transitions.add(t.TransitionName), "Duplicate transition: " + t.TransitionName);
            check(new HashSet<>(t.InputPlaceName).size() == t.InputPlaceName.size(), "Duplicate input arc");
            for (String input : t.InputPlaceName)
                check(all.contains(input) && !constants.contains(input), "Invalid consumed input: " + input);
            Set<String> available = new HashSet<>(constants); available.addAll(t.InputPlaceName);
            for (GuardMapping g : t.GuardMappingList) {
                for (Condition c = g.condition; c != null; c = c.NextCondition) {
                    check(all.contains(c.PlaceName1), "Dangling condition: " + c.PlaceName1);
                    if (c.PlaceName2 != null) check(all.contains(c.PlaceName2), "Dangling comparison");
                }
                for (Activation a : g.Activations) {
                    if (a.InputPlaceName != null)
                        check(available.contains(a.InputPlaceName), "Unbooked activation input: " + a.InputPlaceName);
                    if (a.InputPlaceNamesWithWeight != null) for (PlaceNameWithWeight p : a.InputPlaceNamesWithWeight)
                        check(available.contains(p.PlaceName), "Unbooked fuzzy input: " + p.PlaceName);
                    if (a.OutputPlaceName != null && a.Operation != TransitionOperation.DynamicDelay)
                        check(all.contains(a.OutputPlaceName), "Dangling output");
                    if (a.OutputPlaceNames != null) for (String output : a.OutputPlaceNames)
                        check(all.contains(output), "Dangling fuzzy output: " + output);
                    if (a.Operation == TransitionOperation.SendOverNetwork)
                        check(place(net, a.OutputPlaceName) instanceof DataTransfer, "Invalid transfer type");
                }
            }
        }
    }
    static void link(PetriNet from, String output, PetriNet to, String input) {
        link(from, output, to, input, DataFuzzy.class);
    }
    static void link(PetriNet from, String output, PetriNet to, String input, Class<?> type) {
        TransferOperation destination = ((DataTransfer)place(from, output)).Value;
        check(destination.IP_Address.equals("localhost"), "Wrong target host: " + output);
        check(destination.Port.equals(to.NetworkPort.toString()), "Wrong target port: " + output);
        check(destination.TargetPlaceName.equals(input), "Wrong target place: " + output);
        check(type.isInstance(place(to, input)), "Invalid receiving place: " + input);
    }
    public static void main(String[] args) {
        PetriNet intersection = Intersection.createNet();
        PetriNet[] lanes = {Lane1.createNet(), Lane2.createNet(),
                Lane3.createNet(), Lane4.createNet()};
        List<PetriNet> nets = new ArrayList<>(Arrays.asList(lanes)); nets.add(intersection);
        PetriNet supervisor = Supervisor.createNet(), controller = Controller.createNet();
        nets.add(supervisor); nets.add(controller);
        check(supervisor.NetworkPort == 1082 && controller.NetworkPort == 1083, "Wrong control ports");
        rule(intersection, "t1", FLRS_Library.flrsAdd, "P_int1", "P_i1", "P_i2");
        rule(intersection, "t2", FLRS_Library.flrsAdd, "P_int2", "P_i3", "P_i4");
        rule(intersection, "t3", FLRS_Library.flrsAdd, "P_i", "P_int1", "P_int2");
        for (int j = 0; j < 4; j++) {
            int i = j + 1; PetriNet lane = lanes[j];
            if (i == 2) rule(lane, "t_in2", FLRS_Library.flrsAdd, "P_l2", "P_R", "P_st");
            else rule(lane, "t_in"+i, FLRS_Library.flrsMove, "P_l"+i, "P_i"+i);
            rule(lane, "t_send"+i, FLRS_Library.flrsMove, "P_ready"+i, "P_l"+i);
            Activation report = transition(lane, "t_send"+i).GuardMappingList.get(0).Activations.get(1);
            check(report.Operation == TransitionOperation.SendOverNetwork && report.InputPlaceName.equals("P_l"+i)
                    && report.OutputPlaceName.equals("P_supervisor"+i), "Wrong lane report: "+i);
            link(lane, "P_supervisor"+i, supervisor, "f"+i);
            check(place(supervisor, "d"+i) instanceof DataInteger, "Invalid supervisor delay: "+i);
            link(supervisor, "op"+i, controller, "d"+i, DataInteger.class);
            link(controller, "P_TL"+i, lane, "P_TL"+i);
            rule(lane, "t_exit"+i, FLRS_Library.flrsMove,
                    i == 2 ? "P_exit2_ready" : "P_End"+i, "P_o"+i);
            link(lane, "P_out"+i, intersection, "P_i"+i);
            link(intersection, "P_exit"+i, lane, "P_o"+i);
        }

        PetriNet roundabout = Roundabout.createNet(), alley = AlleyST.createNet();
        nets.add(roundabout); nets.add(alley);
        link(alley, "P_out", lanes[1], "P_st");
        link(lanes[1], "P_Ext2", roundabout, "P_i1");
        link(roundabout, "P_out3", lanes[1], "P_R");
        for (int i=1; i<=3; i++) rule(roundabout, "t"+i, FLRS_Library.flrsMove, "L"+i, "P_i"+i);
        rule(roundabout, "t4", FLRS_Library.flrsAdd, "L1L2", "L1", "L2");
        rule(roundabout, "t4_merge3", FLRS_Library.flrsAdd, "L1L2L3", "L1L2", "L3");
        rule(roundabout, "t5", FLRS_Library.flrsMove, "P_out1", "E1");
        rule(roundabout, "t6", FLRS_Library.flrsMove, "P_out2", "E2");

        Set<Integer> ports = new HashSet<>();
        for (PetriNet net : nets) {
            check(ports.add(net.NetworkPort), "Duplicate listening port"); audit(net);
        }
        System.out.println("PASS UVS topology: lane/exit arcs, supervisor, controller, FLRS selection, TCP destinations, unique ports and valid place references.");
    }
}
