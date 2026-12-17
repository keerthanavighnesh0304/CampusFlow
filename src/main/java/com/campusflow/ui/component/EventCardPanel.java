package com.campusflow.ui.component;

import com.campusflow.model.Event;
import com.campusflow.ui.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.function.BiConsumer;

/**
 * Reusable card displaying a single {@link Event}'s schedule, venue, capacity bar,
 * availability status, and an inline registration action when applicable.
 */
public class EventCardPanel extends JPanel {

    public EventCardPanel(Event event,
                          int confirmedCount,
                          boolean alreadyRegistered,
                          BiConsumer<Event, JButton> onRegisterAction) {
        setOpaque(false);
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        int capacity = Math.max(1, event.getCapacity());
        int available = Math.max(0, capacity - confirmedCount);

        // Title + Date stacked cleanly on top so long titles and dates never collide
        JPanel top = new JPanel(new GridLayout(2, 1, 0, 2));
        top.setOpaque(false);

        JLabel titleLabel = new JLabel(event.getTitle());
        titleLabel.setFont(UiTheme.FONT_SECTION);
        UiTheme.markRole(titleLabel, UiTheme.ROLE_TEXT_PRIMARY);

        String dateText = event.getEventDate() != null
                ? event.getEventDate().format(UiTheme.DATE_TIME_FORMAT)
                : "";
        JLabel dateLabel = new JLabel(dateText + "  ·  " + event.getVenue());
        dateLabel.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(dateLabel, UiTheme.ROLE_TEXT_ACCENT);

        top.add(titleLabel);
        top.add(dateLabel);

        // Middle: Registration progress text + capacity bar
        JPanel middle = new JPanel(new GridLayout(2, 1, 0, 5));
        middle.setOpaque(false);

        JLabel venueLabel = new JLabel(confirmedCount + " of " + capacity + " seats filled");
        venueLabel.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(venueLabel, UiTheme.ROLE_TEXT_SECONDARY);

        CapacityBar bar = new CapacityBar();
        bar.setProgress(confirmedCount, capacity);

        middle.add(venueLabel);
        middle.add(bar);

        // Bottom: Seat badge + Action button
        JPanel bottom = new JPanel(new BorderLayout(8, 0));
        bottom.setOpaque(false);

        JLabel seatBadge = new JLabel();
        seatBadge.setFont(UiTheme.FONT_BADGE);
        if (alreadyRegistered) {
            seatBadge.setText("Confirmed");
            UiTheme.markRole(seatBadge, UiTheme.ROLE_TEXT_SUCCESS);
        } else if (available == 0) {
            seatBadge.setText("Full Capacity");
            UiTheme.markRole(seatBadge, UiTheme.ROLE_TEXT_ERROR);
        } else {
            seatBadge.setText(available + " left");
            UiTheme.markRole(seatBadge, UiTheme.ROLE_TEXT_SECONDARY);
        }

        JPanel actionBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actionBox.setOpaque(false);
        if (onRegisterAction != null) {
            JButton actionButton;
            if (alreadyRegistered) {
                actionButton = UiTheme.createOutlineButton("Registered");
                actionButton.setEnabled(false);
            } else if (available == 0) {
                actionButton = UiTheme.createOutlineButton("Full");
                actionButton.setEnabled(false);
            } else {
                actionButton = UiTheme.createPrimaryButton("Register");
                actionButton.addActionListener(e -> onRegisterAction.accept(event, actionButton));
            }
            actionButton.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
            actionBox.add(actionButton);
        }

        bottom.add(seatBadge, BorderLayout.CENTER);
        bottom.add(actionBox, BorderLayout.EAST);

        add(top, BorderLayout.NORTH);
        add(middle, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        UiTheme.Palette p = UiTheme.palette();
        g2.setColor(p.inputBackground());
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        g2.setColor(p.border());
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        g2.dispose();
        super.paintComponent(g);
    }
}
