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
 * Lane 2 for Project 3. Combines feedback from Roundabout with flow from
 * AlleyST, then sends it to Intersection on green. Exit 2 feeds Roundabout.
 */
public class Lane2 {

	public static PetriNet createNet() {
		PetriNet pn = new PetriNet();
		pn.PetriNetName = "Lane 2 - Project 3";
		pn.NetworkPort = 1085;

		// Entry lane places
		// P_R receives Roundabout feedback. Supply a zero token for the first batch.
		DataFuzzy roundaboutInput = new DataFuzzy();
		roundaboutInput.SetName("P_R");
		pn.PlaceList.add(roundaboutInput);

		DataFuzzy alleyInput = new DataFuzzy();
		alleyInput.SetName("P_st");
		pn.PlaceList.add(alleyInput);

		DataFuzzy laneFlow = new DataFuzzy();
		laneFlow.SetName("P_l2");
		pn.PlaceList.add(laneFlow);

		DataFuzzy ready = new DataFuzzy();
		ready.SetName("P_ready2");
		pn.PlaceList.add(ready);

		// P_TL2 receives the traffic light signal from Controller.
		DataFuzzy trafficLight = new DataFuzzy();
		trafficLight.SetName("P_TL2");
		//trafficLight.SetValue(new Fuzzy(0.0F));
		pn.PlaceList.add(trafficLight);

		DataTransfer intersectionOutput = new DataTransfer();
		intersectionOutput.SetName("P_out2");
		intersectionOutput.Value = new TransferOperation("localhost", "1080", "P_i2");
		pn.PlaceList.add(intersectionOutput);

		DataTransfer p_supervisor2 = new DataTransfer();
		p_supervisor2.SetName("P_supervisor2");
		p_supervisor2.Value = new TransferOperation("localhost", String.valueOf(Supervisor.PORT), "f2");
		pn.PlaceList.add(p_supervisor2);

		// Constant Green (ZR)
		DataFuzzy green = new DataFuzzy();
		green.SetName("Green");
		green.SetValue(new Fuzzy(0.0F));
		green.Printable = false;
		pn.ConstantPlaceList.add(green);

		// Entry lane transitions
		// t_in2 combines P_R and P_st into P_l2 using FLRS+.
		PetriTransition merge = new PetriTransition(pn);
		merge.TransitionName = "t_in2";
		merge.InputPlaceName.add("P_R");
		merge.InputPlaceName.add("P_st");

		Condition fromRoundabout = new Condition(merge, "P_R", TransitionCondition.NotNull);
		Condition fromAlley = new Condition(merge, "P_st", TransitionCondition.NotNull);
		fromRoundabout.SetNextCondition(LogicConnector.AND, fromAlley);

		ArrayList<PlaceNameWithWeight> mergeInputs = new ArrayList<>();
		mergeInputs.add(new PlaceNameWithWeight("P_R", 1.0F));
		mergeInputs.add(new PlaceNameWithWeight("P_st", 1.0F));
		ArrayList<String> mergeOutputs = new ArrayList<>();
		mergeOutputs.add("P_l2");

		GuardMapping mergeGuard = new GuardMapping();
		mergeGuard.condition = fromRoundabout;
		mergeGuard.Activations.add(new Activation(merge, FLRS_Library.flrsAdd, mergeInputs, TransitionOperation.FLRS, mergeOutputs));

		merge.GuardMappingList.add(mergeGuard);
		merge.Delay = 0;
		pn.Transitions.add(merge);

		// t_send2 moves the flow to P_ready2 and reports it to Supervisor.f2.
		PetriTransition send = new PetriTransition(pn);
		send.TransitionName = "t_send2";
		send.InputPlaceName.add("P_l2");

		ArrayList<PlaceNameWithWeight> sendInputs = new ArrayList<>();
		sendInputs.add(new PlaceNameWithWeight("P_l2", 1.0F));
		ArrayList<String> sendOutputs = new ArrayList<>();
		sendOutputs.add("P_ready2");

		GuardMapping sendGuard = new GuardMapping();
		sendGuard.condition = new Condition(send, "P_l2", TransitionCondition.NotNull);
		sendGuard.Activations.add(new Activation(send, FLRS_Library.flrsMove, sendInputs, TransitionOperation.FLRS, sendOutputs));
		sendGuard.Activations.add(new Activation(send, "P_l2", TransitionOperation.SendOverNetwork, "P_supervisor2"));

		send.GuardMappingList.add(sendGuard);
		send.Delay = 0;
		pn.Transitions.add(send);

		// t_out2 reads P_TL2 without consuming it and sends flow on green.
		PetriTransition release = new PetriTransition(pn);
		release.TransitionName = "t_out2";
		release.InputPlaceName.add("P_ready2");

		Condition readyFlow = new Condition(release, "P_ready2", TransitionCondition.NotNull);
		Condition greenLight = new Condition(release, "P_TL2", TransitionCondition.Equal, "Green");
		readyFlow.SetNextCondition(LogicConnector.AND, greenLight);

		GuardMapping releaseGuard = new GuardMapping();
		releaseGuard.condition = readyFlow;
		releaseGuard.Activations.add(new Activation(release, "P_ready2", TransitionOperation.SendOverNetwork, "P_out2"));

		release.GuardMappingList.add(releaseGuard);
		release.Delay = 0;
		pn.Transitions.add(release);

		// Exit lane places for the flow received from Intersection
		DataFuzzy exitInput = new DataFuzzy();
		exitInput.SetName("P_o2");
		pn.PlaceList.add(exitInput);

		DataFuzzy exitReady = new DataFuzzy();
		exitReady.SetName("P_exit2_ready");
		pn.PlaceList.add(exitReady);

		DataTransfer roundaboutOutput = new DataTransfer();
		roundaboutOutput.SetName("P_Ext2");
		roundaboutOutput.Value = new TransferOperation("localhost", "1088", "P_i1");
		pn.PlaceList.add(roundaboutOutput);

		// Exit lane transitions
		// t_exit2 moves the intersection flow into P_exit2_ready using FLRS Move.
		PetriTransition exit = new PetriTransition(pn);
		exit.TransitionName = "t_exit2";
		exit.InputPlaceName.add("P_o2");

		ArrayList<PlaceNameWithWeight> exitInputs = new ArrayList<>();
		exitInputs.add(new PlaceNameWithWeight("P_o2", 1.0F));
		ArrayList<String> exitOutputs = new ArrayList<>();
		exitOutputs.add("P_exit2_ready");

		GuardMapping exitGuard = new GuardMapping();
		exitGuard.condition = new Condition(exit, "P_o2", TransitionCondition.NotNull);
		exitGuard.Activations.add(new Activation(exit, FLRS_Library.flrsMove, exitInputs, TransitionOperation.FLRS, exitOutputs));

		exit.GuardMappingList.add(exitGuard);
		exit.Delay = 0;
		pn.Transitions.add(exit);

		// t_send_exit2 sends P_exit2_ready to Roundabout.P_i1.
		PetriTransition sendExit = new PetriTransition(pn);
		sendExit.TransitionName = "t_send_exit2";
		sendExit.InputPlaceName.add("P_exit2_ready");

		GuardMapping sendExitGuard = new GuardMapping();
		sendExitGuard.condition = new Condition(sendExit, "P_exit2_ready", TransitionCondition.NotNull);
		sendExitGuard.Activations.add(new Activation(sendExit, "P_exit2_ready", TransitionOperation.SendOverNetwork, "P_Ext2"));

		sendExit.GuardMappingList.add(sendExitGuard);
		sendExit.Delay = 0;
		pn.Transitions.add(sendExit);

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
