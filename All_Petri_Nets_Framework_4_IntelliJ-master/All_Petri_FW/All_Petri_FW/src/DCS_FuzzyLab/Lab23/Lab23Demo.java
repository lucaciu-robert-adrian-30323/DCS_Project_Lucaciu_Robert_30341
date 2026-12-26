package DCS_FuzzyLab.Lab23;

import Components.PetriNet;
import DCS_FuzzyLab.RoomHeatingSystem.HTC;
import DCS_FuzzyLab.RoomHeatingSystem.ORC;
import DCS_FuzzyLab.RoomHeatingSystem.WheatherInput;
import DCS_FuzzyLab.RoomHeatingSystem.HeaterTankPlant;
import DCS_FuzzyLab.Comparator.Comparator;
import DCS_FuzzyLab.Comparator.ComparatorInput;
import DCS_FuzzyLab.OETPN_C.*;
import javax.swing.*;
import java.nio.file.*;
import static DCS_FuzzyLab.Lab23.NetSupport.*;

/** Opens the real framework windows and original component nets. Click Start in
 * receiver windows first, then the coordinator/reference source as instructed. */
public final class Lab23Demo {
    /** The actual HTC and tank nets; only the unused room destination is omitted
     * from this standalone demo. The original HeaterTankPlant keeps both outputs. */
    public static PetriNet[] createHTCDemo(Path referenceFile, int total, int step) throws Exception {
        if(step<1 || step>=total) throw new IllegalArgumentException("Treapta trebuie sa fie intre 1 si total-1.");
        Files.createDirectories(referenceFile.toAbsolutePath().getParent());
        try(java.io.PrintWriter out=new java.io.PrintWriter(Files.newBufferedWriter(referenceFile))) {
            for(int sample=0;sample<total;sample++) out.println("P1:"+(sample<step?.40f:.35f)+"F");
        }
        PetriNet[] nets=createHeatingLoop();
        nets[1].InputCompletionPlace="P3"; // wait for the final plant response
        nets[1].SetInputFile(referenceFile.toString());
        return nets;
    }

    public static PetriNet[] createORCDemo(Path weatherFile, int total, int step) throws Exception {
        if(step<1 || step>=total) throw new IllegalArgumentException("Treapta trebuie sa fie intre 1 si total-1.");
        float[] weather = new float[total];
        java.util.Arrays.fill(weather, 0, step, -.35f);
        java.util.Arrays.fill(weather, step, total, -.40f);
        WheatherInput.writeORC(weatherFile, weather);

        PetriNet[] heating = createHeatingLoop();
        PetriNet orc = ORC.createNet();
        orc.SetInputFile(weatherFile.toString());
        return new PetriNet[]{heating[0], heating[1], orc};
    }

    private static PetriNet[] createHeatingLoop() {
        PetriNet plant=HeaterTankPlant.createNet();
        PetriNet controller=HTC.createNet();
        transition(plant,"t_22").GuardMappingList.get(0).Activations
            .removeIf(a -> "sendHeat".equals(a.OutputPlaceName));
        plant.PlaceList.removeIf(p -> "sendHeat".equals(p.GetName()));
        plant.Delay=50; controller.Delay=50;
        return new PetriNet[]{plant,controller};
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(()->{
            JFrame f=new JFrame("DCS - modelele originale din laborator");f.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            JPanel p=new JPanel();
            JComboBox<String> model=new JComboBox<>(new String[]{"Comparator existent","PI initial","PI ponderi reglate","PI proces modificat","PID figura din PNG","HTC PI + HeaterTankPlant","ORC + HTC PI + HeaterTankPlant"});

            JSpinner stepAt=new JSpinner(new SpinnerNumberModel(25,1,200,1));
            JSpinner samples=new JSpinner(new SpinnerNumberModel(60,2,500,1));
            JLabel stepLabel=new JLabel("Treapta .55 -> .35 dupa esantionul:");
            p.add(stepLabel);p.add(stepAt);
            model.addActionListener(e->{
                int selection=model.getSelectedIndex();
                boolean heating=selection>=5;
                if(selection==6) stepLabel.setText("Afara -.35 -> -.40 dupa esantionul:");
                else if(heating) stepLabel.setText("Treapta .40 -> .35 dupa esantionul:");
                else stepLabel.setText("Treapta .55 -> .35 dupa esantionul:");
                stepAt.setValue(selection==6?40:heating?60:25);
                samples.setValue(selection==6?80:heating?120:60);
                f.pack();
            });
            p.add(new JLabel("Total esantioane:"));p.add(samples);
            JButton open=new JButton("Deschide retelele Petri");p.add(model);p.add(open);f.add(p);
            open.addActionListener(e->{try {
                int selection=model.getSelectedIndex();Files.createDirectories(dataPath(".").toAbsolutePath());
                if(selection==0) {
                    ComparatorInput.generate(dataPath("comparator.txt"),200);PetriNet n=Comparator.createNet();n.NetworkPort=0;n.SetInputFile(dataPath("comparator.txt").toString());show(n);
                    JOptionPane.showMessageDialog(f,"Apasa Start in Comparator, apoi Show graph. Sunt folosite T0, T1 si TOut din clasa existenta.");
                } else if(selection<5) {
                    int step=((Number)stepAt.getValue()).intValue(),total=((Number)samples.getValue()).intValue();
                    OETPNInput.generate(dataPath("OETPNInput.txt"),total,step);
                    PetriNet plant=Plant.createNet(selection==3?.75f:.5f,selection==3?.4f:.7f);
                    PetriNet controller=selection==4?PIController.createPIDNet(true):PIController.createNet(.8f,selection==1?.2f:-.4f,1.2f);
                    PetriNet parent=OETPN.createNet();set(parent,"Cc_2_y",0);parent.SetInputFile(dataPath("OETPNInput.txt").toString());
                    show(plant);show(controller);show(parent);
                    JOptionPane.showMessageDialog(f,"Porneste Plant si Controller, apoi OETPN. Treapta .55 -> .35 este dupa "+step+" esantioane, nu tick-uri interne.\nIn OETPN selecteaza r si Cp_o_y, apoi Show graph (actualizare live).\nReteaua completa este vizibila inainte de Start; PID include ramura D (T8/T9) in desenul clasic.\nNu porni simultan alta varianta pe aceleasi porturi.");

                } else if(selection==5) {
                    int step=((Number)stepAt.getValue()).intValue(),total=((Number)samples.getValue()).intValue();
                    PetriNet[] nets=createHTCDemo(dataPath("HTC-demo.txt"),total,step);
                    show(nets[0]);show(nets[1]);
                    JOptionPane.showMessageDialog(f,"Porneste mai intai Heater Tank Plant, apoi HTC.\n"
                        +"In HTC selecteaza P2 (referinta) si P3 (temperatura apei), apoi Show graph.\n"
                        +"In Heater Tank Plant: x2 = temperatura apei, u = comanda de incalzire.\n"
                        +"Referinta .40 -> .35 dupa "+step+" esantioane; total "+total+".\n"
                        +"HTC include T6[1], T7 si T8 din partea mov. La final opreste si centrala.\n"
                        +"Inchide/opreste variantele anterioare inainte sa folosesti aceleasi porturi.");
                } else if(selection==6) {
                    int step=((Number)stepAt.getValue()).intValue(),total=((Number)samples.getValue()).intValue();
                    PetriNet[] nets=createORCDemo(dataPath("ORC-demo.txt"),total,step);
                    for(PetriNet net:nets) show(net);
                    JOptionPane.showMessageDialog(f,"Apasa Start in Heater Tank Plant, apoi HTC, apoi ORC.\n"
                        +"In ORC compara P1 (temperatura exterioara) cu P4 (referinta calculata).\n"
                        +"In HTC compara P2 (referinta primita) cu P3 (temperatura apei).\n"
                        +"Afara: -.35 -> -.40. Referinta apei: .35 -> .40. Valorile sunt normalizate.\n"
                        +"La final opreste HTC si centrala. Inchide variantele anterioare care folosesc aceleasi porturi.");
                }
            }catch(Exception ex){JOptionPane.showMessageDialog(f,ex.toString());}});
            p.setPreferredSize(new java.awt.Dimension(1060,100));
            f.pack();f.setLocationRelativeTo(null);f.setVisible(true);
        });
    }
}
