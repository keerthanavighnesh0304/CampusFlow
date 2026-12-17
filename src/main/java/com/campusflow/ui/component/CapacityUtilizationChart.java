package com.campusflow.ui.component;

import com.campusflow.model.Event;
import com.campusflow.ui.util.UiTheme;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Custom Java 2D horizontal bar chart visualizing real-time capacity utilization
 * across persisted campus events without introducing external chart libraries or fake data.
 */
public class CapacityUtilizationChart extends JPanel {

    private static final int MAX_BARS = 6;

    private List<Event> events = Collections.emptyList();
    private Map<Integer, Integer> confirmedCounts = Collections.emptyMap();

    public CapacityUtilizationChart() {
        setOpaque(false);
        setPreferredSize(new Dimension(420, 230));
    }

    public void setData(List<Event> events, Map<Integer, Integer> confirmedCounts) {
        if (events == null || events.isEmpty()) {
            this.events = Collections.emptyList();
        } else {
            List<Event> copy = new ArrayList<>();
            for (Event e : events) {
                if (e != null) {
                    copy.add(e);
                    if (copy.size() >= MAX_BARS) {
                        break;
                    }
                }
            }
            this.events = copy;
        }
        this.confirmedCounts = confirmedCounts != null ? confirmedCounts : Collections.emptyMap();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        UiTheme.Palette p = UiTheme.palette();
        int w = getWidth();
        int h = getHeight();

        if (events.isEmpty()) {
            g2.setFont(UiTheme.FONT_BODY);
            g2.setColor(p.secondaryText());
            String empty = "No events available to chart capacity utilization.";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(empty, Math.max(0, (w - fm.stringWidth(empty)) / 2), h / 2);
            g2.dispose();
            return;
        }

        int rowCount = events.size();
        int topPad = 6;
        int rowHeight = Math.max(32, Math.min(44, (h - topPad) / Math.max(1, rowCount)));

        for (int i = 0; i < rowCount; i++) {
            Event event = events.get(i);
            int confirmed = Math.max(0, confirmedCounts.getOrDefault(event.getId(), 0));
            int cap = Math.max(1, event.getCapacity());
            double ratio = Math.min(1.0, (double) confirmed / cap);
            int pct = (int) Math.round(ratio * 100);

            int y = topPad + i * rowHeight;

            // Event title on left, "X / Y (P%)" on right
            g2.setFont(UiTheme.FONT_SMALL);
            g2.setColor(p.primaryText());
            String title = ellipsize(event.getTitle(), g2.getFontMetrics(), Math.max(120, w - 140));
            g2.drawString(title, 0, y + 12);

            String stats = confirmed + " / " + event.getCapacity() + " (" + pct + "%)";
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(p.secondaryText());
            g2.drawString(stats, Math.max(0, w - fm.stringWidth(stats)), y + 12);

            // Bar track
            int barY = y + 18;
            int barH = 10;
            g2.setColor(p.inputBackground());
            g2.fillRoundRect(0, barY, w - 1, barH, barH, barH);
            g2.setColor(p.border());
            g2.drawRoundRect(0, barY, w - 1, barH, barH, barH);

            if (confirmed > 0) {
                int fillW = Math.max(barH, (int) Math.round((w - 1) * ratio));
                if (ratio >= 1.0) {
                    g2.setColor(p.danger());
                } else if (ratio >= 0.85) {
                    g2.setColor(UiTheme.getMode() == UiTheme.Mode.NIGHT
                            ? Color.decode("#FBBF24")
                            : Color.decode("#D97706"));
                } else {
                    g2.setPaint(new GradientPaint(0, barY, p.primaryAccent(), fillW, barY, p.highlight()));
                }
                g2.fillRoundRect(0, barY, Math.min(w - 1, fillW), barH, barH, barH);
            }
        }
        g2.dispose();
    }

    private static String ellipsize(String text, FontMetrics fm, int maxWidth) {
        if (text == null) {
            return "";
        }
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int limit = maxWidth - fm.stringWidth(ellipsis);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (fm.stringWidth(sb.toString() + ch) > limit) {
                break;
            }
            sb.append(ch);
        }
        return sb + ellipsis;
    }
}
