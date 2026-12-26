import Components.*;
import DataObjects.*;
import DataOnly.*;
import UVS_fuzzy.*;
import Interfaces.PetriObject;

/** Exercises Sheet 3 including an entire intersection -> roundabout -> lane 2 feedback batch. */
public class Project3Verification extends UVSFuzzyVerification {
    static void route(PetriNet from, String transition, PetriNet to) throws Exception {
        deliver(to, networkFire(from, transition, 1).get(0));
    }
    static void target(PetriNet net, String output, String port, String name) {
        check(place(net, output) instanceof DataTransfer, "Expected transfer: " + output);
        TransferOperation transfer = ((DataTransfer)place(net, output)).Value;
        check(transfer.Port.equals(port) && transfer.TargetPlaceName.equals(name), "Wrong destination: " + output);
    }
    public static void main(String[] args) throws Exception {
        PetriNet lane = Lane2.createNet(), alley = AlleyST.createNet();
        PetriNet roundabout = Roundabout.createNet();
        PetriNet intersection = Intersection.createNet();
        PetriNet supervisor = Supervisor.createNet();
        target(alley, "P_out", "1085", "P_st");
        target(lane, "P_Ext2", "1088", "P_i1");
        target(roundabout, "P_out3", "1085", "P_R");
        check(place(lane, "P_R").GetValue() == null, "Roundabout feedback should start empty");
        check(!transition(alley, "t_send").CheckConditions(), "Alley must wait for input");
        place(lane, "P_R").SetValue(new Fuzzy(0F));
        check(!transition(lane, "t_in2").CheckConditions(), "Lane must wait for alley input");
        check(!transition(roundabout, "t1").CheckConditions(), "Roundabout must wait for exit 2");
        place(alley, "P_i").SetValue(new Fuzzy(.4F));
        route(alley, "t_send", lane);
        fire(lane, "t_in2"); near(fuzzy(lane,"P_l2").Value,.4F);
        check(place(lane,"P_R").GetValue() == null && place(lane,"P_st").GetValue() == null,
                "Merge must consume both inputs");
        route(lane,"t_send2",supervisor);
        near(fuzzy(supervisor,"f2").Value,.4F);
        place(lane,"P_TL2").SetValue(new Fuzzy(-1F));
        check(!transition(lane,"t_out2").CheckConditions(), "Red blocks lane 2");
        place(lane,"P_TL2").SetValue(new Fuzzy(1F));
        check(!transition(lane,"t_out2").CheckConditions(), "Yellow blocks lane 2");
        place(lane,"P_TL2").SetValue(new Fuzzy(0F));
        route(lane,"t_out2",intersection);
        PetriNet[] others = {Lane1.createNet(), Lane3.createNet(), Lane4.createNet()};
        int[] indices = {1,3,4};
        for(int j=0;j<3;j++) {
            int i=indices[j]; PetriNet n=others[j];
            fire(n,"t_in"+i); route(n,"t_send"+i,supervisor);
            place(n,"P_TL"+i).SetValue(new Fuzzy(0F));
            route(n,"t_out"+i,intersection);
        }
        fire(supervisor,"T0");
        fire(intersection,"t1"); fire(intersection,"t2"); fire(intersection,"t3");
        fire(intersection,"t_s"); route(intersection,"t_out2",lane);
        fire(lane,"t_exit2");
        near(fuzzy(lane,"P_exit2_ready").Value,.5F);
        route(lane,"t_send_exit2",roundabout);
        near(fuzzy(roundabout,"P_i1").Value,.5F);
        fire(roundabout,"t1"); fire(roundabout,"t2"); fire(roundabout,"t3");
        fire(roundabout,"t4"); near(fuzzy(roundabout,"L1L2").Value,.7F);
        fire(roundabout,"t4_merge3");
        float total=fuzzy(roundabout,"L1L2L3").Value;
        near(total,.88F); // FLRS+ uses its rule matrix, including saturation.
        fire(roundabout,"t_s");
        for(int i=1;i<=3;i++) {
            Fuzzy result=fuzzy(roundabout,"E"+i);
            near(result.Value,total*.33F);
            check(result.Vector.toString().equals(new Fuzzy(result.Value).Vector.toString()),"Stale split vector");
        }
        fire(roundabout,"t5"); fire(roundabout,"t6");
        near(fuzzy(roundabout,"P_out1").Value,.29F); // Framework memberships round to 2 decimals.
        near(fuzzy(roundabout,"P_out2").Value,.29F);
        route(roundabout,"t7",lane);
        near(fuzzy(lane,"P_R").Value,total*.33F);
        check(!transition(lane,"t_in2").CheckConditions(),"Feedback must wait for next ST batch");
        place(alley,"P_i").SetValue(new Fuzzy(.1F)); route(alley,"t_send",lane);
        fire(lane,"t_in2"); near(fuzzy(lane,"P_l2").Value,.39F);
        route(lane,"t_send2",supervisor);
        near(fuzzy(supervisor,"f2").Value,.39F);
        check(place(lane,"P_Ext2") instanceof DataTransfer,"Exit transfer overwritten");
        check(place(roundabout,"P_out3") instanceof DataTransfer,"Feedback transfer overwritten");
        for(int j=0;j<3;j++) {
            int i=indices[j]; PetriNet n=others[j];
            route(intersection,"t_out"+i,n); fire(n,"t_exit"+i);
            near(fuzzy(n,"P_End"+i).Value,i==1 ? .25F : .12F);
        }
        check(!transition(roundabout,"t4").CheckConditions(),"Consumed batches must not repeat");
        System.out.println("PASS Project 3: alley, FLRS+ lane merge, light gating, exit 2 TCP, roundabout merges, 0.33 split, feedback and next lane batch.");
    }
}
