import Components.*;
import DataObjects.*;
import DataOnly.*;
import Interfaces.PetriObject;
import Utilities.DataOverNetwork;
import UVS_fuzzy.*;
import java.net.*;
import java.io.*;
import java.util.*;

/** Run with assertions implemented explicitly; no Swing or occupied project ports required. */
public class UVSFuzzyVerification {
    static PetriObject place(PetriNet net, String name) {
        return net.PlaceList.stream().filter(p -> p.GetName().equals(name)).findFirst().orElseThrow();
    }
    static PetriTransition transition(PetriNet net, String name) {
        return net.Transitions.stream().filter(t -> t.TransitionName.equals(name)).findFirst().orElseThrow();
    }
    static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    static void near(float actual, float expected) {
        check(Math.abs(actual - expected) < 0.00001F, actual + " != " + expected);
    }
    static void fire(PetriNet net, String name) throws Exception {
        PetriTransition t = transition(net, name);
        check(t.CheckConditions(), "Transition disabled: " + name);
        t.BookTokens(); t.Activate();
    }
    static Fuzzy fuzzy(PetriNet net, String name) { return (Fuzzy) place(net, name).GetValue(); }
    // Exercise actual TCP serialization using an ephemeral loopback receiver.
    static List<PetriObject> networkFire(PetriNet net, String name, int count) throws Exception {
        try (ServerSocket receiver = new ServerSocket(0, 50, InetAddress.getLoopbackAddress())) {
            receiver.setSoTimeout(3000);
            for (PetriObject p : net.PlaceList) if (p instanceof DataTransfer) {
                ((DataTransfer)p).Value.IP_Address = receiver.getInetAddress().getHostAddress();
                ((DataTransfer)p).Value.Port = Integer.toString(receiver.getLocalPort());
            }
            fire(net, name);
            List<PetriObject> received = new ArrayList<>();
            for (int i = 0; i < count; i++) try (Socket socket = receiver.accept();
                    ObjectInputStream input = new ObjectInputStream(socket.getInputStream())) {
                received.add(((DataOverNetwork)input.readObject()).petriObject);
            }
            return received;
        }
    }
    static void deliver(PetriNet net, PetriObject received) {
        place(net, received.GetName()).SetValue(received.GetValue());
    }
    static void verifySupervisor(PetriNet[] lanes) throws Exception {
        PetriNet supervisor = Supervisor.createNet(), controller = Controller.createNet();
        PetriTransition t0 = transition(supervisor, "T0");
        // Bit 0 represents lane 1, bit 3 lane 4. Each row lists d1 through d4.
        int[][] delays = {
            {5,5,5,5}, {8,4,4,4}, {4,8,4,4}, {6,6,4,4},
            {4,4,8,4}, {6,4,6,4}, {4,6,6,4}, {6,6,6,2},
            {4,4,4,8}, {6,4,4,6}, {4,6,4,6}, {6,6,2,6},
            {4,4,6,6}, {6,2,6,6}, {2,6,6,6}, {5,5,5,5}
        };
        for (int mask=0; mask<delays.length; mask++) {
            for (int i=1; i<=4; i++) {
                PetriNet lane = lanes[i-1];
                float flow = (mask & (1 << (i-1))) == 0 ? 0F : 1F;
                if (i == 2) place(lane, "P_R").SetValue(new Fuzzy(0F));
                place(lane, i == 2 ? "P_st" : "P_i"+i).SetValue(new Fuzzy(flow));
                fire(lane, "t_in"+i);
                PetriObject report = networkFire(lane, "t_send"+i, 1).get(0);
                check(report instanceof DataFuzzy && report.GetName().equals("f"+i), "Wrong lane report");
                deliver(supervisor, report);
                near(fuzzy(supervisor, "f"+i).Value, flow);
                near(fuzzy(lane, "P_ready"+i).Value, flow);
            }
            if (mask == 0) for (int i=1; i<=4; i++) {
                place(supervisor, "f"+i).SetValue(null);
                check(!t0.CheckConditions(), "T0 must wait for f"+i);
                place(supervisor, "f"+i).SetValue(new Fuzzy(i == 1 ? .99F : 0F)); // Only PL is a jam.
            }
            long matches = t0.GuardMappingList.stream().filter(g -> g.condition.CheckCondition()).count();
            check(matches == 1, "Expected exactly one T0 guard for mask "+mask);
            fire(supervisor, "T0");
            for (int i=1; i<=4; i++) {
                String d = "d"+i;
                check(place(supervisor, "f"+i).GetValue() == null, "T0 must consume f"+i);
                PetriObject delay = networkFire(supervisor, "T"+i, 1).get(0);
                check(delay instanceof DataInteger && delay.GetName().equals(d), "Wrong delay transfer");
                deliver(controller, delay);
                check(place(controller, d).GetValue().equals(delays[mask][i-1]), "Wrong "+d+" for mask "+mask);
                check(place(supervisor, d).GetValue() == null, "Unconsumed delay: "+d);
            }
            if (mask == 1) {
                networkFire(controller, "T1", 1);
                PetriTransition t2 = transition(controller, "T2");
                check(t2.CheckConditions(), "Controller T2 must be ready");
                t2.BookTokens();
                check(t2.Delay == 8, "Controller T2 must book the received d1");
            }
        }
    }
    public static void main(String[] args) throws Exception {
        check(new Fuzzy(0).equals(new Fuzzy(0)), "Fuzzy value equality");
        check(!new Fuzzy(0).equals(new Fuzzy(1)), "Distinct fuzzy signals");
        PetriNet intersection = Intersection.createNet();
        PetriNet[] lanes = {Lane1.createNet(), Lane2.createNet(), Lane3.createNet(), Lane4.createNet()};
        PetriNet roundabout = Roundabout.createNet();
        place(lanes[1], "P_R").SetValue(new Fuzzy(0F));
        place(lanes[1], "P_st").SetValue(new Fuzzy(.4F));
        for(int i=0;i<4;i++) {
            DataTransfer destination = (DataTransfer)place(intersection, "P_exit"+(i+1));
            check(destination.Value.Port.equals(Integer.toString(1084+i)) &&
                    destination.Value.TargetPlaceName.equals("P_o"+(i+1)), "Exit routed to wrong lane");
        }
        for (PetriObject p : intersection.PlaceList) if (p.GetName().matches("P_i[1-4]"))
            check(p.GetValue() == null, "Phantom initial intersection flow");
        // Check every entry of the FLRS+ rule matrix through the real activation.
        float[] zones = {-1F, -.5F, 0F, .5F, 1F};
        for (float x : zones) for (float y : zones) {
            PetriNet n = Intersection.createNet();
            place(n, "P_i1").SetValue(new Fuzzy(x)); place(n, "P_i2").SetValue(new Fuzzy(y));
            fire(n, "t1"); near(fuzzy(n, "P_int1").Value, Math.max(-1F, Math.min(1F, x+y)));
        }
        for (int i=0; i<4; i++) {
            int lane = i+1;
            fire(lanes[i], "t_in"+lane);
            PetriObject report = networkFire(lanes[i], "t_send"+lane, 1).get(0);
            near(((Fuzzy)report.GetValue()).Value, fuzzy(lanes[i], "P_ready"+lane).Value);
            check(!transition(lanes[i], "t_out"+lane).CheckConditions(), "Wait for controller signal");
            check(place(lanes[i], "P_out"+lane) instanceof DataTransfer, "Transfer overwritten");
            place(lanes[i], "P_TL"+lane).SetValue(new Fuzzy(-1F));
            check(!transition(lanes[i], "t_out"+lane).CheckConditions(), "Manual red must block");
            place(lanes[i], "P_TL"+lane).SetValue(new Fuzzy(1F));
            check(!transition(lanes[i], "t_out"+lane).CheckConditions(), "Manual yellow must block");
            place(lanes[i], "P_TL"+lane).SetValue(new Fuzzy(0F));
            deliver(intersection, networkFire(lanes[i], "t_out"+lane, 1).get(0));
            near(fuzzy(lanes[i], "P_TL"+lane).Value, 0F);
        }
        fire(intersection,"t1"); fire(intersection,"t2"); fire(intersection,"t3");
        float total = fuzzy(intersection,"P_i").Value;
        fire(intersection,"t_s"); float[] shares = {.25F,.50F,.12F,.12F};
        for (int i=0; i<4; i++) {
            Fuzzy result = fuzzy(intersection,"P_i_out"+(i+1));
            near(result.Value, total*shares[i]);
            check(result.Vector.toString().equals(new Fuzzy(result.Value).Vector.toString()), "Stale product memberships");
            deliver(lanes[i],networkFire(intersection,"t_out"+(i+1),1).get(0));
            fire(lanes[i],"t_exit"+(i+1));
            check(place(lanes[i],"P_o"+(i+1)).GetValue() == null, "Exit must consume its token");
            if (i == 1) {
                deliver(roundabout, networkFire(lanes[i], "t_send_exit2", 1).get(0));
                near(fuzzy(roundabout, "P_i1").Value, total * shares[i]);
                check(place(lanes[i], "P_R").GetValue() == null, "Exit must not bypass Roundabout");
                check(place(lanes[i], "P_st").GetValue() == null, "Exit must not reinject alley input");
            } else {
                near(fuzzy(lanes[i], "P_End"+(i+1)).Value, total * shares[i]);
                check(place(lanes[i], "P_i"+(i+1)).GetValue() == null, "Exit must not reinject lane input");
            }
        }
        // Weighted products must neither mutate inputs/constants nor leave stale memberships.
        PetriNet weighted=Intersection.createNet();
        place(weighted,"P_i").SetValue(new Fuzzy(.8F));
        transition(weighted,"t_s").GuardMappingList.get(0).Activations.get(0).InputPlaceNamesWithWeight.get(0).Weight=.5F;
        fire(weighted,"t_s"); near(fuzzy(weighted,"P_i_out1").Value,.1F);
        near(fuzzy(weighted,"P_i_out2").Value,.4F);
        verifySupervisor(lanes);
        System.out.println("PASS: 25 FLRS+ rules, light gating, 16 supervisor cases, TCP transfers, controller delay, split memberships, weighted products and exit flows.");
    }
}
