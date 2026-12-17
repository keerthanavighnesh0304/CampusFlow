package com.campusflow.ui.component;

import com.campusflow.model.Event;
import com.campusflow.ui.util.UiTheme;
import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.awt.image.BufferedImage;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

class DashboardComponentsTest {

    @Test
    void metricCardHandlesValuesAndNullsAcrossThemes() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MetricCard card = new MetricCard(
                    "Events",
                    "Published upcoming",
                    VectorIcon.Kind.EVENTS,
                    () -> UiTheme.palette().primaryAccent()
            );
            card.setSize(220, 110);
            card.setValue("12");
            card.setValue("Extremely Long Event Title Here");
            card.setValue(null);
            card.setSubtitle(null);

            BufferedImage img = new BufferedImage(220, 110, BufferedImage.TYPE_INT_ARGB);
            UiTheme.setMode(UiTheme.Mode.NIGHT);
            assertDoesNotThrow(() -> card.paint(img.getGraphics()));
            UiTheme.setMode(UiTheme.Mode.MORNING);
            assertDoesNotThrow(() -> card.paint(img.getGraphics()));
        });
    }

    @Test
    void capacityBarAndChartRenderEmptyAndPopulatedDataWithoutErrors() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CapacityBar bar = new CapacityBar();
            bar.setSize(160, 12);
            bar.setProgress(0, 0);
            bar.setProgress(25, 50);
            bar.setProgress(45, 50);
            bar.setProgress(50, 50);

            BufferedImage barImg = new BufferedImage(160, 12, BufferedImage.TYPE_INT_ARGB);
            assertDoesNotThrow(() -> bar.paint(barImg.getGraphics()));

            CapacityUtilizationChart chart = new CapacityUtilizationChart();
            chart.setSize(420, 230);
            chart.setData(null, null);

            BufferedImage chartImg = new BufferedImage(420, 230, BufferedImage.TYPE_INT_ARGB);
            assertDoesNotThrow(() -> chart.paint(chartImg.getGraphics()));

            Event e1 = new Event(1, "Hackathon", "24h event", "MB102",
                    LocalDateTime.of(2026, 12, 18, 10, 0), 50, 1, LocalDateTime.now());
            Event e2 = new Event(2, "Robotics Fair", "Expo", "Auditorium",
                    LocalDateTime.of(2026, 12, 20, 14, 0), 100, 1, LocalDateTime.now());
            chart.setData(List.of(e1, e2), Map.of(1, 50, 2, 20));
            UiTheme.setMode(UiTheme.Mode.NIGHT);
            assertDoesNotThrow(() -> chart.paint(chartImg.getGraphics()));
            UiTheme.setMode(UiTheme.Mode.MORNING);
            assertDoesNotThrow(() -> chart.paint(chartImg.getGraphics()));
        });
    }

    @Test
    void eventCardPanelAndSidebarButtonWorkInBothThemes() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Event event = new Event(1, "Cloud Workshop", "Hands-on", "Lab 3",
                    LocalDateTime.of(2026, 12, 22, 11, 0), 30, 1, LocalDateTime.now());
            AtomicBoolean clicked = new AtomicBoolean(false);
            EventCardPanel card = new EventCardPanel(event, 12, false, (ev, btn) -> clicked.set(true));
            card.setSize(320, 150);

            BufferedImage img = new BufferedImage(320, 150, BufferedImage.TYPE_INT_ARGB);
            assertDoesNotThrow(() -> card.paint(img.getGraphics()));

            SidebarNavButton nav = new SidebarNavButton("Overview", VectorIcon.Kind.OVERVIEW);
            nav.setSize(205, 42);
            nav.setActive(true);
            assertEquals("Overview", nav.getText());
            BufferedImage navImg = new BufferedImage(205, 42, BufferedImage.TYPE_INT_ARGB);
            assertDoesNotThrow(() -> nav.paint(navImg.getGraphics()));

            for (VectorIcon.Kind kind : VectorIcon.Kind.values()) {
                VectorIcon icon = VectorIcon.themedPrimary(kind, 16);
                assertDoesNotThrow(() -> icon.paintIcon(nav, navImg.getGraphics(), 0, 0));
            }
        });
    }
}
