package com.campusflow.ui.component;

import com.campusflow.ui.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.function.Supplier;

/**
 * Analytics KPI card displaying a title, icon badge, prominent value, and descriptive subtext
 * with a subtle colored accent bar.
 */
public class MetricCard extends JPanel {

    private static final Font VALUE_FONT_LARGE = new Font(Font.SANS_SERIF, Font.BOLD, 24);
    private static final Font VALUE_FONT_COMPACT = new Font(Font.SANS_SERIF, Font.BOLD, 15);
    private static final Font VALUE_FONT_XS = new Font(Font.SANS_SERIF, Font.BOLD, 13);

    private final JLabel titleLabel = new JLabel();
    private final JLabel valueLabel = new JLabel("0");
    private final JLabel subtitleLabel = new JLabel();
    private final Supplier<Color> accentSupplier;

    public MetricCard(String title, String subtitle, VectorIcon.Kind iconKind, Supplier<Color> accentSupplier) {
        this.accentSupplier = accentSupplier;
        setOpaque(false);
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        titleLabel.setText(title);
        titleLabel.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(titleLabel, UiTheme.ROLE_TEXT_SECONDARY);

        valueLabel.setFont(VALUE_FONT_LARGE);
        UiTheme.markRole(valueLabel, UiTheme.ROLE_TEXT_PRIMARY);

        subtitleLabel.setText(subtitle);
        subtitleLabel.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(subtitleLabel, UiTheme.ROLE_TEXT_SECONDARY);

        JPanel topRow = new JPanel(new BorderLayout(8, 0));
        topRow.setOpaque(false);
        topRow.add(titleLabel, BorderLayout.CENTER);
        topRow.add(new IconBadge(iconKind, accentSupplier), BorderLayout.EAST);

        JPanel bottomStack = new JPanel(new GridLayout(2, 1, 0, 2));
        bottomStack.setOpaque(false);
        bottomStack.add(valueLabel);
        bottomStack.add(subtitleLabel);

        add(topRow, BorderLayout.NORTH);
        add(bottomStack, BorderLayout.CENTER);
    }

    public void setValue(String text) {
        String display = text != null ? text : "0";
        valueLabel.setText(display);
        if (display.length() > 16) {
            valueLabel.setFont(VALUE_FONT_XS);
        } else if (display.length() > 10) {
            valueLabel.setFont(VALUE_FONT_COMPACT);
        } else {
            valueLabel.setFont(VALUE_FONT_LARGE);
        }
    }

    public void setSubtitle(String text) {
        subtitleLabel.setText(text != null ? text : "");
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        UiTheme.Palette p = UiTheme.palette();
        int w = getWidth();
        int h = getHeight();

        Color shadow = UiTheme.getMode() == UiTheme.Mode.NIGHT
                ? new Color(0, 0, 0, 44)
                : new Color(37, 36, 58, 14);
        g2.setColor(shadow);
        g2.fillRoundRect(2, 3, w - 4, h - 4, 16, 16);

        g2.setColor(p.cardBackground());
        g2.fillRoundRect(0, 0, w - 2, h - 3, 14, 14);

        g2.setColor(p.border());
        g2.drawRoundRect(0, 0, w - 2, h - 3, 14, 14);

        Color accent = accentSupplier.get();
        g2.setColor(accent);
        g2.fillRoundRect(16, h - 6, Math.max(24, w / 4), 3, 3, 3);

        g2.dispose();
        super.paintComponent(g);
    }

    private static final class IconBadge extends JPanel {
        private final VectorIcon icon;
        private final Supplier<Color> accentSupplier;

        IconBadge(VectorIcon.Kind kind, Supplier<Color> accentSupplier) {
            this.accentSupplier = accentSupplier;
            this.icon = new VectorIcon(kind, 16, accentSupplier);
            setOpaque(false);
            setPreferredSize(new Dimension(32, 32));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color accent = accentSupplier.get();
            g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 32));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            icon.paintIcon(this, g2, (getWidth() - icon.getIconWidth()) / 2, (getHeight() - icon.getIconHeight()) / 2);
            g2.dispose();
        }
    }
}
