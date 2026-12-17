package com.campusflow.ui.component;

import com.campusflow.ui.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Modern sidebar navigation button featuring an icon, hover tint, and a distinctive
 * vertical purple gradient bar when active.
 */
public class SidebarNavButton extends JButton {

    private final VectorIcon.Kind iconKind;
    private boolean active;
    private boolean hovered;

    public SidebarNavButton(String text, VectorIcon.Kind iconKind) {
        super(text);
        this.iconKind = iconKind;

        setFont(UiTheme.FONT_BODY_BOLD);
        setHorizontalAlignment(SwingConstants.LEFT);
        setIconTextGap(12);
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 12));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        setPreferredSize(new Dimension(205, 42));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                repaint();
            }
        });

        setIcon(new VectorIcon(iconKind, 16, () -> active ? UiTheme.palette().primaryAccent() : UiTheme.palette().secondaryText()));
        refreshAppearance();
    }

    public void setActive(boolean active) {
        this.active = active;
        refreshAppearance();
        repaint();
    }

    public void refreshAppearance() {
        UiTheme.Palette p = UiTheme.palette();
        setFont(active ? UiTheme.FONT_BODY_BOLD : UiTheme.FONT_BODY);
        setForeground(active ? p.primaryText() : p.secondaryText());
    }

    @Override
    protected void paintComponent(Graphics g) {
        UiTheme.Palette p = UiTheme.palette();
        Color expectedFg = active ? p.primaryText() : p.secondaryText();
        if (!expectedFg.equals(getForeground())) {
            setForeground(expectedFg);
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();

        if (active) {
            Color bg = new Color(p.primaryAccent().getRed(), p.primaryAccent().getGreen(), p.primaryAccent().getBlue(), 34);
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, w - 1, h - 1, 10, 10);

            g2.setPaint(new GradientPaint(0, 4, p.primaryAccent(), 0, h - 4, p.highlight()));
            g2.fillRoundRect(0, 6, 4, h - 12, 4, 4);
        } else if (hovered) {
            Color bg = new Color(p.primaryAccent().getRed(), p.primaryAccent().getGreen(), p.primaryAccent().getBlue(), 16);
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, w - 1, h - 1, 10, 10);
        }

        g2.dispose();
        super.paintComponent(g);
    }
}
