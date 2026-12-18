package signals.action;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.event.KeyEvent;
import java.io.File;
import javax.swing.*;
import org.junit.jupiter.api.Test;

class ProjectActionTest {
    @Test void nameAndShortcutIdentifyEditableWork() {
        var save = ProjectAction.save();
        var open = ProjectAction.open();
        assertEquals("Save Project…", save.getValue(Action.NAME));
        assertEquals("Open Project…", open.getValue(Action.NAME));
        assertEquals(KeyEvent.VK_S, ((KeyStroke)save.getValue(Action.ACCELERATOR_KEY)).getKeyCode());
        assertEquals(KeyEvent.VK_O, ((KeyStroke)open.getValue(Action.ACCELERATOR_KEY)).getKeyCode());
        assertNotEquals(open.getValue(Action.ACCELERATOR_KEY),
                new Operate1DAction().getValue(Action.ACCELERATOR_KEY));
        assertNotEquals(open.getValue(Action.ACCELERATOR_KEY),
                new Operate2DAction().getValue(Action.ACCELERATOR_KEY));
        assertTrue(save.getValue(Action.SHORT_DESCRIPTION).toString().contains("inputs"));
    }

    @Test void appendJustOneProjectExtension() {
        assertEquals(new File("Signals/first.try.ssproj"), ProjectAction.projectName(new File("Signals/first.try")));
        assertEquals(new File("other.SSPROJ"), ProjectAction.projectName(new File("other.SSPROJ")));
    }
}
