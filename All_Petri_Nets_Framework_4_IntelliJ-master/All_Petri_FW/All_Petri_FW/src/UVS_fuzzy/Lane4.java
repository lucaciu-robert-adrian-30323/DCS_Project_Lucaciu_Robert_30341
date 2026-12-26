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
 * Lane 4 - Urban Vehicle Flow Control System using FLETPNs
 *
 * Places:
 *   - P_i4: Input flow place
 *   - P_l4: Lane flow place
 *   - P_TL4: Traffic light signal from Controller or InputFuzzy (Red=NL, Green=ZR, Yellow=PL)
 *   - P_out4: DataTransfer sending flow to Intersection (port 1080, place P_i4)
 *   - P_supervisor4: DataTransfer sending flow to Supervisor.f4
 */
public class Lane4 {

	public static PetriNet createNet() {
		PetriNet pn = new PetriNet();
		pn.PetriNetName = "Lane 4";
		pn.NetworkPort = 1087;

		// ----------------------------------------------------------------
		// PLACES
		// ----------------------------------------------------------------
		DataFuzzy p_i4 = new DataFuzzy();
		p_i4.SetName("P_i4");
		p_i4.SetValue(new Fuzzy(0.3F)); // Sample initial incoming vehicle flow
		pn.PlaceList.add(p_i4);

		DataFuzzy p_l4 = new DataFuzzy();
		p_l4.SetName("P_l4");
		pn.PlaceList.add(p_l4);

		// P_TL4 receives the traffic light signal from Controller.
		DataFuzzy p_tl4 = new DataFuzzy();
		p_tl4.SetName("P_TL4");
		//p_tl4.SetValue(new Fuzzy(0.0F)); // Green for the lab without a controller
		pn.PlaceList.add(p_tl4);

		DataTransfer p_out4 = new DataTransfer();
		p_out4.SetName("P_out4");
		p_out4.Value = new TransferOperation("localhost", "1080", "P_i4");
		pn.PlaceList.add(p_out4);

		DataTransfer p_supervisor4 = new DataTransfer();
		p_supervisor4.SetName("P_supervisor4");
		p_supervisor4.Value = new TransferOperation("localhost", String.valueOf(Supervisor.PORT), "f4");
		pn.PlaceList.add(p_supervisor4);

		DataFuzzy ready = new DataFuzzy();
		ready.SetName("P_ready4");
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

		// t_in4: move flow from P_i4 to P_l4 (FLRS Move)
		PetriTransition t_in4 = new PetriTransition(pn);
		t_in4.TransitionName = "t_in4";
		t_in4.InputPlaceName.add("P_i4");

		Condition cin4 = new Condition(t_in4, "P_i4", TransitionCondition.NotNull);
		GuardMapping grd_in4 = new GuardMapping();
		grd_in4.condition = cin4;

		ArrayList<PlaceNameWithWeight> in4_inputs = new ArrayList<>();
		in4_inputs.add(new PlaceNameWithWeight("P_i4", 1.0F));
		ArrayList<String> in4_outputs = new ArrayList<>();
		in4_outputs.add("P_l4");

		grd_in4.Activations.add(new Activation(t_in4, FLRS_Library.flrsMove, in4_inputs, TransitionOperation.FLRS, in4_outputs));
		t_in4.GuardMappingList.add(grd_in4);
		t_in4.Delay = 0;
		pn.Transitions.add(t_in4);

		// t_send4 moves the flow to P_ready4 and reports it to Supervisor.f4.
		PetriTransition send = new PetriTransition(pn);
		send.TransitionName = "t_send4";
		send.InputPlaceName.add("P_l4");
		GuardMapping report = new GuardMapping();
		report.condition = new Condition(send, "P_l4", TransitionCondition.NotNull);
		ArrayList<PlaceNameWithWeight> reportInputs = new ArrayList<>();
		reportInputs.add(new PlaceNameWithWeight("P_l4", 1.0F));
		ArrayList<String> reportOutputs = new ArrayList<>();
		reportOutputs.add("P_ready4");
		report.Activations.add(new Activation(send, FLRS_Library.flrsMove, reportInputs, TransitionOperation.FLRS, reportOutputs));
		report.Activations.add(new Activation(send, "P_l4", TransitionOperation.SendOverNetwork, "P_supervisor4"));
		send.GuardMappingList.add(report);
		send.Delay = 0;
		pn.Transitions.add(send);

		// Read the light without consuming/restoring an obsolete signal.
		PetriTransition t_out4 = new PetriTransition(pn);
		t_out4.TransitionName = "t_out4";
		t_out4.InputPlaceName.add("P_ready4");
		Condition flow = new Condition(t_out4, "P_ready4", TransitionCondition.NotNull);
		Condition light = new Condition(t_out4, "P_TL4", TransitionCondition.Equal, "Green");
		flow.SetNextCondition(LogicConnector.AND, light);
		GuardMapping release = new GuardMapping();
		release.condition = flow;
		release.Activations.add(new Activation(t_out4, "P_ready4", TransitionOperation.SendOverNetwork, "P_out4"));
		t_out4.GuardMappingList.add(release);
		t_out4.Delay = 0;
		pn.Transitions.add(t_out4);

		// ----------------------------------------------------------------
		// START
		// ----------------------------------------------------------------
		// Exit lane 4: receives the corresponding split flow from Intersection.
		DataFuzzy exitInput = new DataFuzzy();
		exitInput.SetName("P_o4");
		pn.PlaceList.add(exitInput);
		DataFuzzy exitEnd = new DataFuzzy();
		exitEnd.SetName("P_End4");
		pn.PlaceList.add(exitEnd);
		PetriTransition exitTransition = new PetriTransition(pn);
		exitTransition.TransitionName = "t_exit4";
		exitTransition.InputPlaceName.add("P_o4");
		GuardMapping exitGuard = new GuardMapping();
		exitGuard.condition = new Condition(exitTransition, "P_o4", TransitionCondition.NotNull);
		ArrayList<PlaceNameWithWeight> exitInputs = new ArrayList<>();
		exitInputs.add(new PlaceNameWithWeight("P_o4", 1.0F));
		ArrayList<String> exitOutputs = new ArrayList<>();
		exitOutputs.add("P_End4");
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
