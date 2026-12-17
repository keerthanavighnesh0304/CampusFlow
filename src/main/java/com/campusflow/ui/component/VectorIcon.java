package com.campusflow.ui.component;

import com.campusflow.ui.util.UiTheme;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.util.function.Supplier;

/**
 * Lightweight vector {@link Icon} rendered via Java 2D so navigation items, metric cards,
 * and buttons stay crisp at any DPI and adapt dynamically to Night and Morning themes.
 */
public class VectorIcon implements Icon {

    public enum Kind {
        OVERVIEW,
        EVENTS,
        TICKET,
        STAR,
        USERS,
        LOGOUT,
        PLUS,
        EDIT,
        SEARCH,
        CHECK,
        CANCEL,
        SEAT
    }

    private final Kind kind;
    private final int size;
    private final Supplier<Color> colorSupplier;

    public VectorIcon(Kind kind, int size, Supplier<Color> colorSupplier) {
        this.kind = kind;
        this.size = size;
        this.colorSupplier = colorSupplier;
    }

    public static VectorIcon themedPrimary(Kind kind, int size) {
        return new VectorIcon(kind, size, () -> UiTheme.palette().primaryText());
    }

    public static VectorIcon themedAccent(Kind kind, int size) {
        return new VectorIcon(kind, size, () -> UiTheme.palette().primaryAccent());
    }

    public static VectorIcon white(Kind kind, int size) {
        return new VectorIcon(kind, size, () -> Color.WHITE);
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.translate(x, y);
        g2.setColor(colorSupplier.get());
        float strokeWidth = Math.max(1.5f, size / 10.5f);
        g2.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        int p = 2;
        int w = size - 4;
        int h = size - 4;

        switch (kind) {
            case OVERVIEW -> {
                int box = (w - 3) / 2;
                g2.drawRoundRect(p, p, box, box, 3, 3);
                g2.drawRoundRect(p + box + 3, p, box, box, 3, 3);
                g2.drawRoundRect(p, p + box + 3, box, box, 3, 3);
                g2.drawRoundRect(p + box + 3, p + box + 3, box, box, 3, 3);
            }
            case EVENTS -> {
                g2.drawRoundRect(p, p + 2, w, h - 2, 3, 3);
                g2.drawLine(p, p + 6, p + w, p + 6);
                g2.drawLine(p + 4, p, p + 4, p + 3);
                g2.drawLine(p + w - 4, p, p + w - 4, p + 3);
            }
            case TICKET -> {
                g2.drawRoundRect(p, p + 3, w, h - 6, 3, 3);
                g2.drawLine(p + 5, p + 7, p + w - 4, p + 7);
                g2.drawLine(p + 5, p + 10, p + w - 6, p + 10);
            }
            case STAR -> {
                Path2D star = buildStarPath(size / 2.0, size / 2.0, size * 0.42, size * 0.19);
                g2.draw(star);
            }
            case USERS -> {
                g2.drawOval(p + 2, p + 1, 6, 6);
                g2.drawArc(p, p + 8, 10, 7, 0, 180);
                g2.drawOval(p + 9, p + 2, 5, 5);
                g2.drawArc(p + 8, p + 9, 7, 5, 0, 140);
            }
            case LOGOUT -> {
                g2.drawLine(p + 7, p + 1, p + 2, p + 1);
                g2.drawLine(p + 2, p + 1, p + 2, p + h);
                g2.drawLine(p + 2, p + h, p + 7, p + h);
                g2.drawLine(p + 6, size / 2, p + w, size / 2);
                g2.drawLine(p + w - 3, size / 2 - 3, p + w, size / 2);
                g2.drawLine(p + w - 3, size / 2 + 3, p + w, size / 2);
            }
            case PLUS -> {
                g2.drawLine(size / 2, p + 2, size / 2, size - p - 2);
                g2.drawLine(p + 2, size / 2, size - p - 2, size / 2);
            }
            case EDIT -> {
                g2.drawLine(p + 2, p + h - 2, p + w - 3, p + 2);
                g2.drawLine(p + w - 5, p + 1, p + w - 1, p + 5);
                g2.drawLine(p + 1, p + h, p + 4, p + h);
            }
            case SEARCH -> {
                int r = (int) (w * 0.65);
                g2.drawOval(p, p, r, r);
                g2.drawLine(p + r - 1, p + r - 1, p + w, p + h);
            }
            case CHECK -> {
                g2.drawOval(p, p, w, h);
                g2.drawLine(p + 4, size / 2, size / 2 - 1, p + h - 4);
                g2.drawLine(size / 2 - 1, p + h - 4, p + w - 3, p + 4);
            }
            case CANCEL -> {
                g2.drawOval(p, p, w, h);
                g2.drawLine(p + 4, p + 4, p + w - 4, p + h - 4);
                g2.drawLine(p + w - 4, p + 4, p + 4, p + h - 4);
            }
            case SEAT -> {
                g2.drawRoundRect(p + 2, p + 1, w - 4, h - 5, 3, 3);
                g2.drawLine(p, p + h - 3, p + w, p + h - 3);
                g2.drawLine(p + 3, p + h - 3, p + 3, p + h);
                g2.drawLine(p + w - 3, p + h - 3, p + w - 3, p + h);
            }
        }
        g2.dispose();
    }

    private static Path2D buildStarPath(double cx, double cy, double outerR, double innerR) {
        Path2D path = new Path2D.Double();
        for (int i = 0; i < 10; i++) {
            double angle = Math.toRadians(-90 + i * 36);
            double r = (i % 2 == 0) ? outerR : innerR;
            double px = cx + Math.cos(angle) * r;
            double py = cy + Math.sin(angle) * r;
            if (i == 0) {
                path.moveTo(px, py);
            } else {
                path.lineTo(px, py);
            }
        }
        path.closePath();
        return path;
    }
}
