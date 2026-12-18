package signals.gui.operation;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.media.jai.Interpolation;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.border.Border;
import javax.swing.border.EtchedBorder;

import signals.core.Operation;
import signals.operation.InterpolationUser;

@SuppressWarnings("serial")
public class InterpolationOptionsPanel extends OperationOptionsPanel implements ActionListener {

	public InterpolationOptionsPanel( Operation dependent ) {
		
		super( dependent );
		
		JPanel choices = new JPanel();
		choices.setLayout(new BoxLayout(choices, BoxLayout.PAGE_AXIS));
		ButtonGroup methods = new ButtonGroup();
		for (int mode : new int[]{Interpolation.INTERP_NEAREST, Interpolation.INTERP_BILINEAR,
				Interpolation.INTERP_BICUBIC, Interpolation.INTERP_BICUBIC_2}) {
			JRadioButton button = new JRadioButton(InterpolationUser.label(mode));
			button.setActionCommand(Integer.toString(mode));
			button.setSelected(mode == getInterpolation());
			button.addActionListener(this);
			methods.add(button);
			choices.add(button);
		}

		Border loweredetched = BorderFactory.createEtchedBorder(EtchedBorder.LOWERED);
		Border title = BorderFactory.createTitledBorder(
			       loweredetched, "Interpolation");
		choices.setBorder(title);

		add(choices);
		
	}

	public void actionPerformed(ActionEvent e) {
		
		setInterpolation( (Integer.parseInt(e.getActionCommand())) );
		updateInterface();
	}
	
	public void setInterpolation( int interpolation ) {
		
		((InterpolationUser)dependent).setInterpolation( interpolation ); 
	}
	
	public int getInterpolation() {
		
		return ((InterpolationUser)dependent).getInterpolation(); 
	}
}
