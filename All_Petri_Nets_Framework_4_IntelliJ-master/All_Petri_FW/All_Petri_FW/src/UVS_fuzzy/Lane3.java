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
 * Lane 3 - Urban Vehicle Flow Control System using FLETPNs
 *
 * Places:
 *   - P_i3: Input flow place
 *   - P_l3: Lane flow place
 *   - P_TL3: Traffic light signal from Controller or InputFuzzy (Red=NL, Green=ZR, Yellow=PL)
 *   - P_out3: DataTransfer sending flow to Intersection (port 1080, place P_i3)
 *   - P_supervisor3: DataTransfer sending flow to Supervisor.f3
 */
public class Lane3 {

	public static PetriNet createNet() {
		PetriNet pn = new PetriNet();
		pn.PetriNetName = "Lane 3";
		pn.NetworkPort = 1086;

		// ----------------------------------------------------------------
		// PLACES
		// ----------------------------------------------------------------
		DataFuzzy p_i3 = new DataFuzzy();
		p_i3.SetName("P_i3");
		p_i3.SetValue(new Fuzzy(0.5F)); // Sample initial incoming vehicle flow
		pn.PlaceList.add(p_i3);

		DataFuzzy p_l3 = new DataFuzzy();
		p_l3.SetName("P_l3");
		pn.PlaceList.add(p_l3);

		// P_TL3 receives the traffic light signal from Controller.
		DataFuzzy p_tl3 = new DataFuzzy();
		p_tl3.SetName("P_TL3");
		//p_tl3.SetValue(new Fuzzy(0.0F)); // Green for the lab without a controller
		pn.PlaceList.add(p_tl3);

		DataTransfer p_out3 = new DataTransfer();
		p_out3.SetName("P_out3");
		p_out3.Value = new TransferOperation("localhost", "1080", "P_i3");
		pn.PlaceList.add(p_out3);

		DataTransfer p_supervisor3 = new DataTransfer();
		p_supervisor3.SetName("P_supervisor3");
		p_supervisor3.Value = new TransferOperation("localhost", String.valueOf(Supervisor.PORT), "f3");
		pn.PlaceList.add(p_supervisor3);

		DataFuzzy ready = new DataFuzzy();
		ready.SetName("P_ready3");
		pn.PlaceList.add(ready);

		// Constant Green: ZR <0, 0, 1, 0, 0> = 0.0F
		DataFuzzy green = new DataFuzzy();
		green.SetName("Green");
		green.SetValue(new Fuzzy(0.0F));
		green.Printable = false;
		pn.ConstantPlaceList.add(green);

		// ----------------------------------------------------------------
		// TRANSITIONS
		// ----------------------------------------------------------------

		// t_in3: move flow from P_i3 to P_l3 (FLRS Move)
		PetriTransition t_in3 = new PetriTransition(pn);
		t_in3.TransitionName = "t_in3";
		t_in3.InputPlaceName.add("P_i3");

		Condition cin3 = new Condition(t_in3, "P_i3", TransitionCondition.NotNull);
		GuardMapping grd_in3 = new GuardMapping();
		grd_in3.condition = cin3;

		ArrayList<PlaceNameWithWeight> in3_inputs = new ArrayList<>();
		in3_inputs.add(new PlaceNameWithWeight("P_i3", 1.0F));
		ArrayList<String> in3_outputs = new ArrayList<>();
		in3_outputs.add("P_l3");

		grd_in3.Activations.add(new Activation(t_in3, FLRS_Library.flrsMove, in3_inputs, TransitionOperation.FLRS, in3_outputs));
		t_in3.GuardMappingList.add(grd_in3);
		t_in3.Delay = 0;
		pn.Transitions.add(t_in3);

		// t_send3 moves the flow to P_ready3 and reports it to Supervisor.f3.
		PetriTransition send = new PetriTransition(pn);
		send.TransitionName = "t_send3";
		send.InputPlaceName.add("P_l3");
		GuardMapping report = new GuardMapping();
		report.condition = new Condition(send, "P_l3", TransitionCondition.NotNull);
		ArrayList<PlaceNameWithWeight> reportInputs = new ArrayList<>();
		reportInputs.add(new PlaceNameWithWeight("P_l3", 1.0F));
		ArrayList<String> reportOutputs = new ArrayList<>();
		reportOutputs.add("P_ready3");
		report.Activations.add(new Activation(send, FLRS_Library.flrsMove, reportInputs, TransitionOperation.FLRS, reportOutputs));
		report.Activations.add(new Activation(send, "P_l3", TransitionOperation.SendOverNetwork, "P_supervisor3"));
		send.GuardMappingList.add(report);
		send.Delay = 0;
		pn.Transitions.add(send);

		// Read the light without consuming/restoring an obsolete signal.
		PetriTransition t_out3 = new PetriTransition(pn);
		t_out3.TransitionName = "t_out3";
		t_out3.InputPlaceName.add("P_ready3");
		Condition flow = new Condition(t_out3, "P_ready3", TransitionCondition.NotNull);
		Condition light = new Condition(t_out3, "P_TL3", TransitionCondition.Equal, "Green");
		flow.SetNextCondition(LogicConnector.AND, light);
		GuardMapping release = new GuardMapping();
		release.condition = flow;
		release.Activations.add(new Activation(t_out3, "P_ready3", TransitionOperation.SendOverNetwork, "P_out3"));
		t_out3.GuardMappingList.add(release);
		t_out3.Delay = 0;
		pn.Transitions.add(t_out3);

		// ----------------------------------------------------------------
		// START
		// ----------------------------------------------------------------
		// Exit lane 3: receives the corresponding split flow from Intersection.
		DataFuzzy exitInput = new DataFuzzy();
		exitInput.SetName("P_o3");
		pn.PlaceList.add(exitInput);
		DataFuzzy exitEnd = new DataFuzzy();
		exitEnd.SetName("P_End3");
		pn.PlaceList.add(exitEnd);
		PetriTransition exitTransition = new PetriTransition(pn);
		exitTransition.TransitionName = "t_exit3";
		exitTransition.InputPlaceName.add("P_o3");
		GuardMapping exitGuard = new GuardMapping();
		exitGuard.condition = new Condition(exitTransition, "P_o3", TransitionCondition.NotNull);
		ArrayList<PlaceNameWithWeight> exitInputs = new ArrayList<>();
		exitInputs.add(new PlaceNameWithWeight("P_o3", 1.0F));
		ArrayList<String> exitOutputs = new ArrayList<>();
		exitOutputs.add("P_End3");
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
