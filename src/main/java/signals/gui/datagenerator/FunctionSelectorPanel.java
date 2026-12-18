package signals.gui.datagenerator;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.ArrayList;
import javax.swing.AbstractAction;
import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.ListModel;
import signals.core.Core;
import signals.core.Deconstructable;
import signals.core.Function;
import signals.core.FunctionProducer;
import signals.core.OperatorSystem;
import signals.gui.ThumbnailProducer;

@SuppressWarnings("serial")
public abstract class FunctionSelectorPanel extends JPanel implements Deconstructable {
    OperationCalculator calculator;
    final ArrayList<FunctionButton> buttons = new ArrayList<>();
    private final ButtonGroup group = new ButtonGroup();
    FunctionProducer selectedFunction;
    FunctionButton selectedButton;
    GUIEventBroadcaster broadcaster;
    OperatorSystem excludeSystem;

    public FunctionSelectorPanel(GUIEventBroadcaster broadcaster, OperatorSystem excludeSystem) {
        this.broadcaster = broadcaster;
        this.excludeSystem = excludeSystem;
        setLayout(new FlowLayout(FlowLayout.LEADING, 5, 5));
        getAccessibleContext().setAccessibleName("Choose an input signal");
        var model = getFunctionListModel();
        for (int i = 0; i < model.getSize(); i++) addChoice((FunctionProducer) model.getElementAt(i));
        if (!buttons.isEmpty()) setCurrentFunction(buttons.getFirst().function);
    }

    private void addChoice(FunctionProducer source) {
        var button = new FunctionButton(source, buttons.size() + 1);
        buttons.add(button);
        group.add(button);
        add(button);
    }

    @Override
    public void deconstruct() {
        for (var button : buttons) {
            group.remove(button);
            button.function = null;
        }
        buttons.clear();
        selectedFunction = null;
        selectedButton = null;
        excludeSystem = null;
        calculator = null;
        broadcaster = null;
        removeAll();
    }

    public void setCalculator(OperationCalculator calculator) {
        this.calculator = calculator;
    }

    public void setCurrentFunction(FunctionProducer function) {
        selectedFunction = function;
        selectedButton = null;
        for (var button : buttons) {
            if (button.function == function) {
                selectedButton = button;
                button.setSelected(true);
                button.reveal();
                return;
            }
        }
        group.clearSelection();
    }

    public void addNewFunction(Function function) {
        addChoice(function);
        revalidate();
        repaint();
        setCurrentFunction(function);
        updateDependents();
    }

    public void modifySelectedFunction(Function function) {
        selectedButton.setFunction(function);
        selectedFunction = function;
        selectedButton.repaint();
        updateDependents();
    }

    public FunctionProducer getFunction() {
        return selectedFunction;
    }

    public void updateDependents() {
        broadcaster.broadcast(this, GUIEvent.Descriptor.MODIFIED, selectedFunction);
    }

    public abstract ListModel getFunctionListModel();
    public abstract Dimension getButtonSize();

    public class FunctionButton extends JToggleButton {
        FunctionProducer function;
        private final int position;

        FunctionButton(FunctionProducer source, int position) {
            this.position = position;
            setFunction(source);
            setPreferredSize(getButtonSize());
            setContentAreaFilled(false);
            setOpaque(true);
            setBackground(Color.WHITE);
            setRolloverEnabled(true);
            updateFrame();
            addChangeListener(e -> updateFrame());
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent event) { reveal(); }
            });
            getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "choose");
            getActionMap().put("choose", new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) { doClick(0); }
            });
            addActionListener(e -> {
                if (function == null) return;
                setCurrentFunction(function);
                updateDependents();
            });
        }

        private void reveal() {
            scrollRectToVisible(new Rectangle(getSize()));
        }

        private void updateFrame() {
            var borders = Core.getBorders();
            setBorder(isSelected() ? borders.getSelectedFrame()
                    : getModel().isRollover() ? borders.getHoverFrame() : borders.getUnselectedFrameTransparent());
        }

        public void setFunction(FunctionProducer source) {
            function = source;
            String label = source instanceof ThumbnailProducer item ? item.getCompactDescriptor() : "Operation result";
            if (label == null || label.isBlank()) label = "Untitled signal";
            String name = "Input " + position + ", " + label;
            getAccessibleContext().setAccessibleName(name);
            setToolTipText(name);
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            var signal = function == null ? null : function.getFunction();
            if (signal != null) signal.paintSmallGraphic((Graphics2D) g);
            if (isFocusOwner()) {
                g.setColor(Color.DARK_GRAY);
                g.drawRect(5, 5, getWidth() - 11, getHeight() - 11);
            }
        }
    }
}
