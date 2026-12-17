package com.campusflow.ui.util;

import com.campusflow.app.AppContext;
import com.campusflow.ui.MainFrame;
import com.campusflow.util.DatabaseConnection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.GraphicsEnvironment;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UiThemeTest {

    @AfterEach
    void resetDefaultMode() {
        UiTheme.setMode(UiTheme.Mode.NIGHT);
    }

    @Test
    void definesExactNightAndMorningPalettes() {
        assertEquals(Color.decode("#191A20"), UiTheme.NIGHT_PALETTE.mainBackground());
        assertEquals(Color.decode("#20212B"), UiTheme.NIGHT_PALETTE.sidebarBackground());
        assertEquals(Color.decode("#262735"), UiTheme.NIGHT_PALETTE.cardBackground());
        assertEquals(Color.decode("#A855F7"), UiTheme.NIGHT_PALETTE.primaryAccent());
        assertEquals(Color.decode("#8B5CF6"), UiTheme.NIGHT_PALETTE.secondaryAccent());
        assertEquals(Color.decode("#D946EF"), UiTheme.NIGHT_PALETTE.highlight());
        assertEquals(Color.decode("#F8FAFC"), UiTheme.NIGHT_PALETTE.primaryText());
        assertEquals(Color.decode("#A1A1B5"), UiTheme.NIGHT_PALETTE.secondaryText());
        assertEquals(Color.decode("#343545"), UiTheme.NIGHT_PALETTE.border());

        assertEquals(Color.decode("#EEF0FF"), UiTheme.MORNING_PALETTE.mainBackground());
        assertEquals(Color.decode("#FFFFFF"), UiTheme.MORNING_PALETTE.sidebarBackground());
        assertEquals(Color.decode("#FFFFFF"), UiTheme.MORNING_PALETTE.cardBackground());
        assertEquals(Color.decode("#A855F7"), UiTheme.MORNING_PALETTE.primaryAccent());
        assertEquals(Color.decode("#9333EA"), UiTheme.MORNING_PALETTE.secondaryAccent());
        assertEquals(Color.decode("#D946EF"), UiTheme.MORNING_PALETTE.highlight());
        assertEquals(Color.decode("#25243A"), UiTheme.MORNING_PALETTE.primaryText());
        assertEquals(Color.decode("#77768C"), UiTheme.MORNING_PALETTE.secondaryText());
        assertEquals(Color.decode("#E5E2F3"), UiTheme.MORNING_PALETTE.border());
    }

    @Test
    void togglesThemeAcrossMainFrameComponents() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(), "Skipping Swing theme test in headless environment");

        UiTheme.setMode(UiTheme.Mode.NIGHT);
        AppContext context = new AppContext(new DatabaseConnection(null, null, null));

        SwingUtilities.invokeAndWait(() -> {
            MainFrame frame = new MainFrame(context);
            try {
                assertEquals(UiTheme.Mode.NIGHT, UiTheme.getMode());
                assertEquals(UiTheme.NIGHT_PALETTE.mainBackground(), frame.getContentPane().getBackground());
                assertEquals("Switch to Morning", frame.getThemeToggleButton().getText());

                frame.toggleTheme();

                assertEquals(UiTheme.Mode.MORNING, UiTheme.getMode());
                assertEquals(UiTheme.MORNING_PALETTE.mainBackground(), frame.getContentPane().getBackground());
                assertEquals("Switch to Night", frame.getThemeToggleButton().getText());
            } finally {
                frame.dispose();
            }
        });
    }
}
