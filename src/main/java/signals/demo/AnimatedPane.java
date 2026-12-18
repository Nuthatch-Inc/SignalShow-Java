package signals.demo;

import java.awt.event.ActionEvent;
import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.Timer;
import signals.core.Deconstructable;
import signals.gui.IconCache;
import signals.gui.ResizablePane;

/** Playback shared by the Argand plot and the finite convolution demonstrations. */
@SuppressWarnings("serial")
public abstract class AnimatedPane extends JPanel implements ResizablePane, Deconstructable {
    private static final int INCREMENT = 50;
    private static final int MIN_DELAY = 16;
    private static final String COPY = "Copy Result to Library";

    private final Timer timer = new Timer(3 * INCREMENT, e -> advance());
    private final Action play = action("Play", "play", this::play);
    private final Action pause = action("Pause", "stop", this::stop);
    private final Action next = action("Next step", "step", this::stepForward);
    private final Action faster = action("Faster", "faster", () -> speed(-INCREMENT));
    private final Action slower = action("Slower", "slower", () -> speed(INCREMENT));
    private final Action reset = action("Return to start", "toBegin", () -> {
        timer.stop();
        toBegin();
        syncButtons(true);
    });
    private final Action finish = action("Finish calculation", "toEnd", () -> {
        timer.stop();
        toEnd();
        syncButtons(false);
    });
    private final Action copy = action(COPY, null, this::export);
    private boolean atStart = true;

    private static Action action(String label, String icon, Runnable perform) {
        AbstractAction action = new AbstractAction(label,
                icon == null ? null : IconCache.getIcon("/demoIcons/" + icon + ".png")) {
            @Override public void actionPerformed(ActionEvent e) {
                if (isEnabled()) perform.run();
            }
        };
        action.putValue(Action.SHORT_DESCRIPTION, label);
        return action;
    }

    private static JButton iconButton(Action action) {
        JButton button = new JButton(action);
        if (button.getIcon() != null) button.setHideActionText(true);
        button.getAccessibleContext().setAccessibleName((String)action.getValue(Action.NAME));
        return button;
    }

    public JComponent createAnimationToolBar() {
        return playbackControls(true);
    }

    protected final JComponent playbackControls(boolean withResult) {
        JPanel bar = new JPanel();
        bar.add(iconButton(reset));
        bar.add(iconButton(slower));
        bar.add(iconButton(next));
        bar.add(iconButton(play));
        bar.add(iconButton(pause));
        bar.add(iconButton(faster));
        if (withResult) {
            bar.add(iconButton(finish));
            bar.add(new JButton(copy));
        }
        syncButtons(true);
        return bar;
    }

    private void syncButtons(boolean initial) {
        atStart = initial;
        boolean ended = !initial && lastStep();
        if (ended) timer.stop();
        boolean running = timer.isRunning();
        play.setEnabled(!running && !ended);
        pause.setEnabled(running);
        next.setEnabled(!running && !ended);
        faster.setEnabled(running && timer.getDelay() > MIN_DELAY);
        slower.setEnabled(running);
        reset.setEnabled(running || !initial);
        finish.setEnabled(!ended);
        boolean partial = !initial && !ended && hasPartialResult();
        copy.setEnabled(partial || ended);
        copy.putValue(Action.NAME, partial ? "Copy Partial Result" : COPY);
        copy.putValue(Action.SHORT_DESCRIPTION, partial
                ? "Copy the computed samples. The remaining positions are zero." : COPY);
    }

    private void speed(int change) {
        int delay = timer.getDelay();
        // Keep the minimum positive, including on pause and resume.
        int nextDelay = delay == MIN_DELAY && change > 0 ? INCREMENT : Math.max(MIN_DELAY, delay + change);
        timer.setDelay(nextDelay);
        timer.setInitialDelay(nextDelay);
        syncButtons(atStart);
    }

    public void play() {
        if (!lastStep()) timer.start();
        syncButtons(atStart && !lastStep());
    }

    public void stop() {
        timer.stop();
        syncButtons(atStart);
    }

    private void advance() {
        if (!lastStep()) step();
        syncButtons(false);
    }

    public void stepForward() {
        if (!timer.isRunning()) advance();
    }

    @Override public void deconstruct() { stop(); }

    protected boolean hasPartialResult() { return false; }
    public boolean lastStep() { return false; }
    public boolean firstStep() { return atStart; }
    public void export() {}
    public void toEnd() {}
    public abstract void toBegin();
    public abstract void step();
    public abstract void stepBack();
}
