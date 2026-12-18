package signals.gui.operation;

import java.awt.FlowLayout;
import java.util.concurrent.ThreadLocalRandom;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import signals.gui.ParameterEditor;
import signals.operation.PhaseDetourHologramOp;

@SuppressWarnings("serial")
public class CGHOptionsPanel extends OperationOptionsPanel {
    public CGHOptionsPanel(PhaseDetourHologramOp operation) {
        super(operation);
        var diffusion = new JCheckBox("Error Diffusion", operation.isErrorDiffusion());
        var random = new JCheckBox("Random Phase", operation.isRandomPhase());
        var wide = new JCheckBox("3-Pixel-Wide Apertures", operation.isWiderApertures());
        var seed = new JSpinner(new SpinnerNumberModel(operation.getPhaseSeed(), 0,
                PhaseDetourHologramOp.MAX_PHASE_SEED, 1));
        var field = ParameterEditor.configureNumberField(seed, 7);
        field.getAccessibleContext().setAccessibleName("Phase seed");
        seed.getAccessibleContext().setAccessibleName("Phase seed");
        var label = new JLabel("Seed");
        label.setLabelFor(seed);
        var reroll = new JButton("Reroll");
        reroll.setToolTipText("Choose a different seed for the random phase.");
        var row = new JPanel(new FlowLayout(FlowLayout.LEADING, 4, 0));
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.add(label);
        row.add(seed);
        row.add(reroll);
        row.setMaximumSize(row.getPreferredSize());
        add(diffusion);
        add(random);
        add(row);
        add(wide);

        Runnable enableSeed = () -> {
            label.setEnabled(random.isSelected());
            seed.setEnabled(random.isSelected());
            reroll.setEnabled(random.isSelected());
        };
        enableSeed.run();
        diffusion.addActionListener(e -> {
            operation.setErrorDiffusion(diffusion.isSelected());
            updateInterface();
        });
        random.addActionListener(e -> {
            operation.setRandomPhase(random.isSelected());
            enableSeed.run();
            updateInterface();
        });
        wide.addActionListener(e -> {
            operation.setWiderApertures(wide.isSelected());
            updateInterface();
        });
        seed.addChangeListener(e -> {
            operation.setPhaseSeed((Integer) seed.getValue());
            updateInterface();
        });
        reroll.addActionListener(e -> {
            // Draw from all valid seeds except the one already in use.
            int next = ThreadLocalRandom.current().nextInt(PhaseDetourHologramOp.MAX_PHASE_SEED);
            seed.setValue(next < operation.getPhaseSeed() ? next : next + 1);
        });
    }
}
