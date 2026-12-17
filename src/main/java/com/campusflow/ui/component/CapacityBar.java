package com.campusflow.ui.component;

import com.campusflow.ui.util.UiTheme;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Custom Java 2D rounded progress bar visualizing event capacity utilization.
 */
public class CapacityBar extends JComponent {

    private int confirmed;
    private int capacity;

    public CapacityBar() {
        setPreferredSize(new Dimension(120, 10));
        setMinimumSize(new Dimension(80, 10));
    }

    public void setProgress(int confirmed, int capacity) {
        this.confirmed = Math.max(0, confirmed);
        this.capacity = Math.max(0, capacity);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        UiTheme.Palette p = UiTheme.palette();
        int w = getWidth();
        int h = getHeight();
        int arc = h;

        g2.setColor(p.inputBackground());
        g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
        g2.setColor(p.border());
        g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);

        if (capacity > 0 && confirmed > 0) {
            double ratio = Math.min(1.0, (double) confirmed / capacity);
            int fillW = Math.max(h, (int) Math.round(w * ratio));
            if (ratio >= 1.0) {
                g2.setColor(p.danger());
            } else if (ratio >= 0.85) {
                g2.setColor(UiTheme.getMode() == UiTheme.Mode.NIGHT
                        ? Color.decode("#FBBF24")
                        : Color.decode("#D97706"));
            } else {
                g2.setPaint(new GradientPaint(0, 0, p.primaryAccent(), fillW, 0, p.highlight()));
            }
            g2.fillRoundRect(0, 0, Math.min(w - 1, fillW), h - 1, arc, arc);
        }

        g2.dispose();
    }
}
