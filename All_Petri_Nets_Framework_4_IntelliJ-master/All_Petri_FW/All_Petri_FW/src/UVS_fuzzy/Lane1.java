package UVS_fuzzy;

import java.util.ArrayList;

import Components.Activation;
import Components.Condition;
import Components.GuardMapping;
import Components.PetriNet;
import Components.PetriNetWindow;
import Components.PetriTransition;
import DataObjects.DataFuzzy;
import DataObjects.DataTransfer;
import DataOnly.Fuzzy;
import DataOnly.PlaceNameWithWeight;
import DataOnly.TransferOperation;
import Enumerations.LogicConnector;
import Enumerations.TransitionCondition;
import Enumerations.TransitionOperation;

/**
 * Lane 1 - Urban Vehicle Flow Control System using FLETPNs
 *
 * Places:
 *   - P_i1: Input flow place
 *   - P_l1: Lane flow place
 *   - P_TL1: Traffic light signal from Controller or InputFuzzy (Red=NL, Green=ZR, Yellow=PL)
 *   - P_out1: DataTransfer sending flow to Intersection (port 1080, place P_i1)
 *   - P_supervisor1: DataTransfer sending flow to Supervisor.f1
 *   - P_ready1: Flow waiting for a green light
 *   - P_o1 and P_End1: Input and end of the exit lane
 *
 * Transitions (adapted from first assignment DCS_UVS Lane T_u1, T_e1 to FLETPN):
 *   - t_in1: Moves flow from P_i1 to P_l1 using FLRS Move
 *   - t_send1: Reports the lane flow and applies FLRS Move to P_ready1
 *   - t_out1: Sends P_ready1 to the intersection ONLY on Green (ZR)
 *   - t_exit1: Moves the flow from P_o1 to P_End1 using FLRS Move
 */
public class Lane1 {

	public static PetriNet createNet() {
		PetriNet pn = new PetriNet();
		pn.PetriNetName = "Lane 1";
		pn.NetworkPort = 1084;

		// Entry lane places
		DataFuzzy p_i1 = new DataFuzzy();
		p_i1.SetName("P_i1");
		p_i1.SetValue(new Fuzzy(0.6F)); // Sample initial incoming vehicle flow
		pn.PlaceList.add(p_i1);

		DataFuzzy p_l1 = new DataFuzzy();
		p_l1.SetName("P_l1");
		pn.PlaceList.add(p_l1);

		// P_TL1 receives the traffic light signal from Controller.
		DataFuzzy p_tl1 = new DataFuzzy();
		p_tl1.SetName("P_TL1");
		//p_tl1.SetValue(new Fuzzy(0.0F)); // Green for the lab without a controller
		pn.PlaceList.add(p_tl1);

		// P_out1: sends flow over network to Intersection input P_i1
		DataTransfer p_out1 = new DataTransfer();
		p_out1.SetName("P_out1");
		p_out1.Value = new TransferOperation("localhost", "1080", "P_i1");
		pn.PlaceList.add(p_out1);

		DataTransfer p_supervisor1 = new DataTransfer();
		p_supervisor1.SetName("P_supervisor1");
		p_supervisor1.Value = new TransferOperation("localhost", String.valueOf(Supervisor.PORT), "f1");
		pn.PlaceList.add(p_supervisor1);

		DataFuzzy ready = new DataFuzzy();
		ready.SetName("P_ready1");
		pn.PlaceList.add(ready);

		// Constant Green: ZR <0, 0, 1, 0, 0> = 0.0F
		DataFuzzy green = new DataFuzzy();
		green.SetName("Green");
		green.SetValue(new Fuzzy(0.0F));
		green.Printable = false;
		pn.ConstantPlaceList.add(green);

		// Entry lane transitions
		// t_in1: move flow from P_i1 to P_l1 (FLRS Move)
		PetriTransition t_in1 = new PetriTransition(pn);
		t_in1.TransitionName = "t_in1";
		t_in1.InputPlaceName.add("P_i1");

		Condition cin1 = new Condition(t_in1, "P_i1", TransitionCondition.NotNull);
		GuardMapping grd_in1 = new GuardMapping();
		grd_in1.condition = cin1;

		ArrayList<PlaceNameWithWeight> in1_inputs = new ArrayList<>();
		in1_inputs.add(new PlaceNameWithWeight("P_i1", 1.0F));
		ArrayList<String> in1_outputs = new ArrayList<>();
		in1_outputs.add("P_l1");

		grd_in1.Activations.add(new Activation(t_in1, FLRS_Library.flrsMove,
				in1_inputs, TransitionOperation.FLRS, in1_outputs));

		t_in1.GuardMappingList.add(grd_in1);
		t_in1.Delay = 0;
		pn.Transitions.add(t_in1);

		// t_send1 moves the flow to P_ready1 and reports it to Supervisor.f1.
		PetriTransition send = new PetriTransition(pn);
		send.TransitionName = "t_send1";
		send.InputPlaceName.add("P_l1");

		GuardMapping report = new GuardMapping();
		report.condition = new Condition(send, "P_l1", TransitionCondition.NotNull);

		ArrayList<PlaceNameWithWeight> reportInputs = new ArrayList<>();
		reportInputs.add(new PlaceNameWithWeight("P_l1", 1.0F));
		ArrayList<String> reportOutputs = new ArrayList<>();
		reportOutputs.add("P_ready1");

		report.Activations.add(new Activation(send, FLRS_Library.flrsMove,
				reportInputs, TransitionOperation.FLRS, reportOutputs));
		report.Activations.add(new Activation(send, "P_l1", TransitionOperation.SendOverNetwork, "P_supervisor1"));

		send.GuardMappingList.add(report);
		send.Delay = 0;
		pn.Transitions.add(send);

		// t_out1 reads P_TL1 without consuming it and sends flow on green.
		PetriTransition t_out1 = new PetriTransition(pn);
		t_out1.TransitionName = "t_out1";
		t_out1.InputPlaceName.add("P_ready1");

		Condition flow = new Condition(t_out1, "P_ready1", TransitionCondition.NotNull);
		Condition light = new Condition(t_out1, "P_TL1", TransitionCondition.Equal, "Green");
		flow.SetNextCondition(LogicConnector.AND, light);

		GuardMapping release = new GuardMapping();
		release.condition = flow;
		release.Activations.add(new Activation(t_out1, "P_ready1",
				TransitionOperation.SendOverNetwork, "P_out1"));

		t_out1.GuardMappingList.add(release);
		t_out1.Delay = 0;
		pn.Transitions.add(t_out1);

		// Exit lane places for the flow received from Intersection
		DataFuzzy exitInput = new DataFuzzy();
		exitInput.SetName("P_o1");
		pn.PlaceList.add(exitInput);

		DataFuzzy exitEnd = new DataFuzzy();
		exitEnd.SetName("P_End1");
		pn.PlaceList.add(exitEnd);

		// t_exit1 moves flow from P_o1 to P_End1 using FLRS Move.
		PetriTransition exitTransition = new PetriTransition(pn);
		exitTransition.TransitionName = "t_exit1";
		exitTransition.InputPlaceName.add("P_o1");

		GuardMapping exitGuard = new GuardMapping();
		exitGuard.condition = new Condition(exitTransition, "P_o1", TransitionCondition.NotNull);

		ArrayList<PlaceNameWithWeight> exitInputs = new ArrayList<>();
		exitInputs.add(new PlaceNameWithWeight("P_o1", 1.0F));
		ArrayList<String> exitOutputs = new ArrayList<>();
		exitOutputs.add("P_End1");

		exitGuard.Activations.add(new Activation(exitTransition, FLRS_Library.flrsMove,
				exitInputs, TransitionOperation.FLRS, exitOutputs));

		exitTransition.GuardMappingList.add(exitGuard);
		exitTransition.Delay = 0;
		pn.Transitions.add(exitTransition);

		pn.Delay = 1000;
		return pn;
	}

	public static void main(String[] args) {
		PetriNet pn = createNet();
		PetriNetWindow frame = new PetriNetWindow(false);
		frame.petriNet = pn;
		frame.setVisible(true);
	}
}
