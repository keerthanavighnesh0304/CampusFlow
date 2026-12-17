package com.campusflow.ui.util;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JViewport;
import javax.swing.ListSelectionModel;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.text.JTextComponent;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;

/**
 * Centralized theme engine supporting Night and Morning palettes, rounded card surfaces,
 * purple gradient accents, focus-aware inputs, and runtime theme switching across Swing components.
 */
public final class UiTheme {

    public static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * Supported application visual themes.
     */
    public enum Mode {
        NIGHT("Night"),
        MORNING("Morning");

        private final String displayName;

        Mode(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    /**
     * Immutable color palette for a theme mode.
     */
    public record Palette(
            Color mainBackground,
            Color sidebarBackground,
            Color cardBackground,
            Color primaryAccent,
            Color secondaryAccent,
            Color highlight,
            Color primaryText,
            Color secondaryText,
            Color border,
            Color inputBackground,
            Color tableSelectionBackground,
            Color danger
    ) {
    }

    public static final Palette NIGHT_PALETTE = new Palette(
            Color.decode("#191A20"),
            Color.decode("#20212B"),
            Color.decode("#262735"),
            Color.decode("#A855F7"),
            Color.decode("#8B5CF6"),
            Color.decode("#D946EF"),
            Color.decode("#F8FAFC"),
            Color.decode("#A1A1B5"),
            Color.decode("#343545"),
            Color.decode("#1E1F2A"),
            new Color(168, 85, 247, 55),
            Color.decode("#EF4444")
    );

    public static final Palette MORNING_PALETTE = new Palette(
            Color.decode("#EEF0FF"),
            Color.decode("#FFFFFF"),
            Color.decode("#FFFFFF"),
            Color.decode("#A855F7"),
            Color.decode("#9333EA"),
            Color.decode("#D946EF"),
            Color.decode("#25243A"),
            Color.decode("#77768C"),
            Color.decode("#E5E2F3"),
            Color.decode("#F8F8FF"),
            new Color(168, 85, 247, 36),
            Color.decode("#DC2626")
    );

    public static final Font FONT_TITLE = new Font(Font.SANS_SERIF, Font.BOLD, 22);
    public static final Font FONT_SUBTITLE = new Font(Font.SANS_SERIF, Font.BOLD, 16);
    public static final Font FONT_SECTION = new Font(Font.SANS_SERIF, Font.BOLD, 14);
    public static final Font FONT_BODY = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font(Font.SANS_SERIF, Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    public static final Font FONT_BADGE = new Font(Font.SANS_SERIF, Font.BOLD, 11);

    private static final String PROP_ROLE = "campusflow.role";
    private static final String PROP_PADDING = "campusflow.cardPadding";
    private static final String PROP_SIDEBAR_BORDER = "campusflow.sidebarBorder";
    private static final String PROP_INPUT_LISTENER = "campusflow.inputFocusWired";

    public static final String ROLE_MAIN_BG = "bg.main";
    public static final String ROLE_SIDEBAR_BG = "bg.sidebar";
    public static final String ROLE_CARD_BG = "bg.card";
    public static final String ROLE_PILL_BG = "bg.pill";
    public static final String ROLE_ACCENT_BANNER = "bg.accentBanner";
    public static final String ROLE_BTN_PRIMARY = "btn.primary";
    public static final String ROLE_BTN_SECONDARY = "btn.secondary";
    public static final String ROLE_BTN_ACCENT = "btn.accent";
    public static final String ROLE_BTN_DANGER = "btn.danger";
    public static final String ROLE_BTN_OUTLINE = "btn.outline";
    public static final String ROLE_TEXT_PRIMARY = "text.primary";
    public static final String ROLE_TEXT_SECONDARY = "text.secondary";
    public static final String ROLE_TEXT_ACCENT = "text.accent";
    public static final String ROLE_TEXT_HIGHLIGHT = "text.highlight";
    public static final String ROLE_TEXT_SUCCESS = "text.success";
    public static final String ROLE_TEXT_ERROR = "text.error";

    private static Mode currentMode = Mode.NIGHT;

    private UiTheme() {
    }

    /**
     * Installs the cross-platform Look and Feel so custom Night/Morning colors render consistently
     * across tabs, table headers, buttons, and dialogs on every OS.
     */
    public static void initLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to default Swing Look and Feel if unavailable.
        }
        applyUiManagerDefaults();
    }

    public static Mode getMode() {
        return currentMode;
    }

    public static Palette palette() {
        return currentMode == Mode.NIGHT ? NIGHT_PALETTE : MORNING_PALETTE;
    }

    public static void setMode(Mode mode) {
        if (mode != null) {
            currentMode = mode;
            applyUiManagerDefaults();
        }
    }

    public static Mode toggleMode() {
        setMode(currentMode == Mode.NIGHT ? Mode.MORNING : Mode.NIGHT);
        return currentMode;
    }

    public static JButton createPrimaryButton(String text) {
        return styleButton(new ThemedButton(text), ROLE_BTN_PRIMARY);
    }

    public static JButton createSecondaryButton(String text) {
        return styleButton(new ThemedButton(text), ROLE_BTN_SECONDARY);
    }

    public static JButton createAccentButton(String text) {
        return styleButton(new ThemedButton(text), ROLE_BTN_ACCENT);
    }

    public static JButton createDangerButton(String text) {
        return styleButton(new ThemedButton(text), ROLE_BTN_DANGER);
    }

    public static JButton createOutlineButton(String text) {
        return styleButton(new ThemedButton(text), ROLE_BTN_OUTLINE);
    }

    /**
     * Creates a rounded card panel styled with the active theme's card surface, subtle elevation, and border.
     */
    public static JPanel createCardPanel(int padding) {
        RoundedCardPanel panel = new RoundedCardPanel(16);
        panel.putClientProperty(PROP_ROLE, ROLE_CARD_BG);
        panel.putClientProperty(PROP_PADDING, padding);
        applyCardStyle(panel, padding);
        return panel;
    }

    /**
     * Creates a compact rounded pill container suitable for header session badges or status chips.
     */
    public static JPanel createPillContainer(int padVertical, int padHorizontal) {
        RoundedPillPanel pill = new RoundedPillPanel(18);
        pill.putClientProperty(PROP_ROLE, ROLE_PILL_BG);
        pill.setBorder(BorderFactory.createEmptyBorder(padVertical, padHorizontal, padVertical, padHorizontal));
        return pill;
    }

    /**
     * Creates a rounded purple-tinted highlight banner panel (e.g. for Most Popular Event callouts).
     */
    public static JPanel createAccentBannerPanel(int padding) {
        AccentBannerPanel banner = new AccentBannerPanel(12);
        banner.putClientProperty(PROP_ROLE, ROLE_ACCENT_BANNER);
        banner.setBorder(BorderFactory.createEmptyBorder(padding, padding + 2, padding, padding + 2));
        return banner;
    }

    /**
     * Creates a rounded gradient monogram emblem (e.g. "CF") for header branding.
     */
    public static JComponent createBrandEmblem(String initials, int size) {
        JComponent emblem = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                Palette p = palette();
                g2.setPaint(new GradientPaint(0, 0, p.primaryAccent(), getWidth(), getHeight(), p.highlight()));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);

                g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(12, size / 2 - 2)));
                g2.setColor(Color.WHITE);
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(initials)) / 2;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(initials, x, y);
                g2.dispose();
            }
        };
        Dimension dim = new Dimension(size, size);
        emblem.setPreferredSize(dim);
        emblem.setMinimumSize(dim);
        emblem.setMaximumSize(dim);
        return emblem;
    }

    /**
     * Creates a thin horizontal purple gradient accent bar ({@code #A855F7 -> #D946EF}).
     */
    public static JComponent createGradientAccentStrip(int height) {
        JComponent strip = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Palette p = palette();
                g2.setPaint(new GradientPaint(0, 0, p.primaryAccent(), getWidth(), 0, p.highlight()));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        strip.setPreferredSize(new Dimension(0, height));
        strip.setMinimumSize(new Dimension(0, height));
        return strip;
    }

    public static Border createCardBorder(int padding) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(palette().border(), 1),
                BorderFactory.createEmptyBorder(padding, padding, padding, padding)
        );
    }

    public static void markRole(JComponent component, String role) {
        component.putClientProperty(PROP_ROLE, role);
        applyRoleStyle(component);
    }

    /**
     * Marks a panel as a sidebar/chrome surface with a themed 1px matte divider on the specified sides.
     */
    public static void markSidebarSurface(JComponent component, int top, int left, int bottom, int right, int padding) {
        component.putClientProperty(PROP_ROLE, ROLE_SIDEBAR_BG);
        component.putClientProperty(PROP_SIDEBAR_BORDER, new int[]{top, left, bottom, right, padding});
        applyRoleStyle(component);
    }

    public static void styleTextInput(JTextComponent field) {
        Palette p = palette();
        field.setFont(FONT_BODY);
        field.setBackground(p.inputBackground());
        field.setForeground(p.primaryText());
        field.setCaretColor(p.primaryText());
        field.setSelectionColor(p.primaryAccent());
        field.setSelectedTextColor(Color.WHITE);
        field.setOpaque(true);
        applyInputBorder(field, field.hasFocus());

        if (!Boolean.TRUE.equals(field.getClientProperty(PROP_INPUT_LISTENER))) {
            field.putClientProperty(PROP_INPUT_LISTENER, Boolean.TRUE);
            field.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    applyInputBorder(field, true);
                }

                @Override
                public void focusLost(FocusEvent e) {
                    applyInputBorder(field, false);
                }
            });
        }
    }

    public static void styleTable(JTable table) {
        Palette p = palette();
        table.setFont(FONT_BODY);
        table.setRowHeight(36);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setBackground(p.cardBackground());
        table.setForeground(p.primaryText());
        table.setSelectionBackground(p.tableSelectionBackground());
        table.setSelectionForeground(p.primaryText());
        table.setGridColor(p.border());
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setFillsViewportHeight(true);

        if (table.getDefaultRenderer(Object.class) == null
                || table.getDefaultRenderer(Object.class).getClass() == DefaultTableCellRenderer.class) {
            table.setDefaultRenderer(Object.class, new ThemedCellRenderer(SwingConstants.LEFT));
        }
        table.setDefaultRenderer(Integer.class, new ThemedCellRenderer(SwingConstants.CENTER));

        JTableHeader header = table.getTableHeader();
        if (header != null) {
            header.setFont(FONT_BODY_BOLD);
            header.setBackground(p.sidebarBackground());
            header.setForeground(p.primaryText());
            header.setPreferredSize(new Dimension(0, 36));
            header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, p.border()));
            header.setReorderingAllowed(false);
            header.setDefaultRenderer(new ThemedHeaderRenderer());
        }
    }

    public static void styleScrollPane(JScrollPane scrollPane) {
        Palette p = palette();
        scrollPane.setBorder(new RoundedLineBorder(p.border(), 10, 1));
        scrollPane.setBackground(p.cardBackground());
        JViewport viewport = scrollPane.getViewport();
        if (viewport != null) {
            viewport.setBackground(p.cardBackground());
        }
    }

    public static void styleTabbedPane(JTabbedPane tabbedPane) {
        Palette p = palette();
        tabbedPane.setFont(FONT_BODY_BOLD);
        tabbedPane.setBackground(p.cardBackground());
        tabbedPane.setForeground(p.primaryText());
        tabbedPane.setOpaque(false);
        tabbedPane.setUI(new ModernTabbedPaneUI());
    }

    /**
     * Recursively applies the active theme palette to an entire Swing component tree.
     */
    public static void applyTheme(Component root) {
        applyUiManagerDefaults();
        if (root == null) {
            return;
        }
        applyThemeRecursive(root);
        root.revalidate();
        root.repaint();
    }

    private static void applyThemeRecursive(Component component) {
        if (component instanceof JComponent jc) {
            Object role = jc.getClientProperty(PROP_ROLE);
            if (role != null) {
                applyRoleStyle(jc);
            }
        }

        if (component instanceof JTextComponent textField) {
            styleTextInput(textField);
        } else if (component instanceof JTable table) {
            styleTable(table);
        } else if (component instanceof JScrollPane scrollPane) {
            styleScrollPane(scrollPane);
        } else if (component instanceof JTabbedPane tabbedPane) {
            styleTabbedPane(tabbedPane);
        }

        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                applyThemeRecursive(child);
            }
        }
    }

    private static void applyRoleStyle(JComponent component) {
        Object roleObj = component.getClientProperty(PROP_ROLE);
        if (!(roleObj instanceof String role)) {
            return;
        }
        Palette p = palette();
        switch (role) {
            case ROLE_MAIN_BG -> component.setBackground(p.mainBackground());
            case ROLE_SIDEBAR_BG -> {
                component.setBackground(p.sidebarBackground());
                Object borderSpec = component.getClientProperty(PROP_SIDEBAR_BORDER);
                if (borderSpec instanceof int[] spec && spec.length == 5) {
                    component.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(spec[0], spec[1], spec[2], spec[3], p.border()),
                            BorderFactory.createEmptyBorder(spec[4], spec[4], spec[4], spec[4])
                    ));
                }
            }
            case ROLE_CARD_BG -> {
                Object padObj = component.getClientProperty(PROP_PADDING);
                int padding = padObj instanceof Integer i ? i : 16;
                applyCardStyle(component, padding);
            }
            case ROLE_PILL_BG, ROLE_ACCENT_BANNER -> component.repaint();
            case ROLE_BTN_PRIMARY -> applyButtonPalette(component, p.primaryAccent(), Color.WHITE, p.primaryAccent());
            case ROLE_BTN_SECONDARY -> applyButtonPalette(component, p.secondaryAccent(), Color.WHITE, p.secondaryAccent());
            case ROLE_BTN_ACCENT -> applyButtonPalette(component, p.highlight(), Color.WHITE, p.highlight());
            case ROLE_BTN_DANGER -> applyButtonPalette(component, p.danger(), Color.WHITE, p.danger());
            case ROLE_BTN_OUTLINE -> applyButtonPalette(component, p.sidebarBackground(), p.primaryText(), p.border());
            case ROLE_TEXT_PRIMARY -> component.setForeground(p.primaryText());
            case ROLE_TEXT_SECONDARY -> component.setForeground(p.secondaryText());
            case ROLE_TEXT_ACCENT -> component.setForeground(p.primaryAccent());
            case ROLE_TEXT_HIGHLIGHT -> component.setForeground(p.highlight());
            case ROLE_TEXT_SUCCESS -> component.setForeground(
                    currentMode == Mode.NIGHT ? Color.decode("#34D399") : Color.decode("#059669"));
            case ROLE_TEXT_ERROR -> component.setForeground(p.danger());
            default -> {
            }
        }
    }

    private static void applyInputBorder(JTextComponent field, boolean focused) {
        Palette p = palette();
        Color borderColor = focused ? p.primaryAccent() : p.border();
        int thickness = focused ? 2 : 1;
        int verticalPad = focused ? 6 : 7;
        int horizontalPad = focused ? 10 : 11;
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor, thickness),
                BorderFactory.createEmptyBorder(verticalPad, horizontalPad, verticalPad, horizontalPad)
        ));
    }

    private static void applyCardStyle(JComponent card, int padding) {
        card.setBackground(palette().cardBackground());
        if (card instanceof RoundedCardPanel) {
            card.setBorder(BorderFactory.createEmptyBorder(padding, padding, padding, padding));
        } else {
            card.setBorder(createCardBorder(padding));
        }
    }

    private static JButton styleButton(JButton button, String role) {
        button.setFont(FONT_BODY_BOLD);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.putClientProperty(PROP_ROLE, role);
        applyRoleStyle(button);
        return button;
    }

    private static void applyButtonPalette(JComponent component, Color bg, Color fg, Color borderColor) {
        component.setBackground(bg);
        component.setForeground(fg);
        if (component instanceof ThemedButton btn) {
            btn.setBorderColor(borderColor);
            btn.setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        } else if (component instanceof JButton btn) {
            btn.setOpaque(true);
            btn.setBorderPainted(true);
            btn.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(borderColor, 1),
                    BorderFactory.createEmptyBorder(8, 15, 8, 15)
            ));
        }
    }

    private static void applyUiManagerDefaults() {
        Palette p = palette();
        UIManager.put("Panel.background", p.mainBackground());
        UIManager.put("OptionPane.background", p.cardBackground());
        UIManager.put("OptionPane.messageForeground", p.primaryText());
        UIManager.put("OptionPane.foreground", p.primaryText());
        UIManager.put("Button.background", p.primaryAccent());
        UIManager.put("Button.foreground", Color.WHITE);
        UIManager.put("Button.focus", p.highlight());
        UIManager.put("Label.foreground", p.primaryText());
        UIManager.put("TextField.background", p.inputBackground());
        UIManager.put("TextField.foreground", p.primaryText());
        UIManager.put("TextField.caretForeground", p.primaryText());
        UIManager.put("PasswordField.background", p.inputBackground());
        UIManager.put("PasswordField.foreground", p.primaryText());
        UIManager.put("PasswordField.caretForeground", p.primaryText());
        UIManager.put("TabbedPane.background", p.sidebarBackground());
        UIManager.put("TabbedPane.foreground", p.primaryText());
        UIManager.put("TabbedPane.selected", p.cardBackground());
        UIManager.put("TabbedPane.unselectedBackground", p.sidebarBackground());
        UIManager.put("TabbedPane.selectHighlight", p.primaryAccent());
        UIManager.put("TabbedPane.focus", p.primaryAccent());
        UIManager.put("TabbedPane.contentAreaColor", p.cardBackground());
        UIManager.put("TabbedPane.borderHightlightColor", p.border());
        UIManager.put("TabbedPane.darkShadow", p.border());
        UIManager.put("TabbedPane.light", p.border());
        UIManager.put("TabbedPane.shadow", p.border());
        UIManager.put("MenuBar.background", p.sidebarBackground());
        UIManager.put("MenuBar.foreground", p.primaryText());
        UIManager.put("Menu.background", p.sidebarBackground());
        UIManager.put("Menu.foreground", p.primaryText());
        UIManager.put("MenuItem.background", p.cardBackground());
        UIManager.put("MenuItem.foreground", p.primaryText());
        UIManager.put("PopupMenu.background", p.cardBackground());
        UIManager.put("PopupMenu.border", BorderFactory.createLineBorder(p.border()));
    }

    /**
     * Builds a compact sidebar user profile card with a gradient initials emblem.
     */
    public static JPanel createUserProfileCard(String fullName, String roleOrDepartment, String email) {
        JPanel card = createPillContainer(10, 12);
        card.setLayout(new BorderLayout(10, 0));

        String initials = extractInitials(fullName);
        JComponent avatar = createBrandEmblem(initials, 34);

        JPanel textCol = new JPanel(new java.awt.GridLayout(3, 1, 0, 1));
        textCol.setOpaque(false);

        JLabel nameLabel = new JLabel(fullName != null ? fullName : "");
        nameLabel.setFont(FONT_BODY_BOLD);
        markRole(nameLabel, ROLE_TEXT_PRIMARY);

        JLabel deptLabel = new JLabel(roleOrDepartment != null ? roleOrDepartment : "");
        deptLabel.setFont(FONT_SMALL);
        markRole(deptLabel, ROLE_TEXT_ACCENT);

        JLabel emailLabel = new JLabel(email != null ? email : "");
        emailLabel.setFont(FONT_SMALL);
        markRole(emailLabel, ROLE_TEXT_SECONDARY);

        textCol.add(nameLabel);
        textCol.add(deptLabel);
        textCol.add(emailLabel);

        card.add(avatar, BorderLayout.WEST);
        card.add(textCol, BorderLayout.CENTER);
        return card;
    }

    private static String extractInitials(String name) {
        if (name == null || name.isBlank()) {
            return "U";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    /**
     * Table cell renderer highlighting registered counts and available seats cleanly across themes.
     */
    public static final class SeatCellRenderer extends DefaultTableCellRenderer {
        private final boolean availabilityColumn;

        public SeatCellRenderer(boolean availabilityColumn) {
            this.availabilityColumn = availabilityColumn;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, false, row, column);
            Palette p = palette();
            boolean night = currentMode == Mode.NIGHT;

            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setFont(FONT_BODY_BOLD);
            label.setBorder(BorderFactory.createEmptyBorder(0, 7, 0, 7));

            if (isSelected) {
                label.setBackground(p.tableSelectionBackground());
            } else {
                Color alt = night ? new Color(43, 44, 60) : new Color(248, 248, 255);
                label.setBackground(row % 2 == 1 ? alt : p.cardBackground());
            }

            if (value instanceof Integer count) {
                if (availabilityColumn) {
                    if (count <= 0) {
                        label.setText("Full");
                        label.setForeground(p.danger());
                    } else if (count <= 5) {
                        label.setForeground(night ? Color.decode("#FBBF24") : Color.decode("#D97706"));
                    } else {
                        label.setForeground(night ? Color.decode("#34D399") : Color.decode("#059669"));
                    }
                } else {
                    label.setForeground(count > 0 ? p.primaryAccent() : p.secondaryText());
                }
            } else {
                label.setForeground(p.primaryText());
            }
            return label;
        }
    }

    /**
     * Table cell renderer coloring CONFIRMED vs CANCELLED registration status cleanly.
     */
    public static final class StatusCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, false, row, column);
            Palette p = palette();
            boolean night = currentMode == Mode.NIGHT;

            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setFont(FONT_BODY_BOLD);
            label.setBorder(BorderFactory.createEmptyBorder(0, 7, 0, 7));

            if (isSelected) {
                label.setBackground(p.tableSelectionBackground());
            } else {
                Color alt = night ? new Color(43, 44, 60) : new Color(248, 248, 255);
                label.setBackground(row % 2 == 1 ? alt : p.cardBackground());
            }

            String text = value != null ? value.toString() : "";
            if ("CONFIRMED".equalsIgnoreCase(text)) {
                label.setForeground(night ? Color.decode("#34D399") : Color.decode("#059669"));
            } else if ("CANCELLED".equalsIgnoreCase(text)) {
                label.setForeground(night ? Color.decode("#FBBF24") : Color.decode("#D97706"));
            } else {
                label.setForeground(p.primaryText());
            }
            return label;
        }
    }

    /**
     * Rounded button with subtle hover lightening and optional purple gradient for primary actions.
     */
    private static final class ThemedButton extends JButton {
        private Color borderColor = Color.GRAY;
        private boolean hovered;

        ThemedButton(String text) {
            super(text);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    if (isEnabled()) {
                        hovered = true;
                        repaint();
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        void setBorderColor(Color borderColor) {
            this.borderColor = borderColor;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            Object role = getClientProperty(PROP_ROLE);
            Palette p = palette();
            int w = getWidth();
            int h = getHeight();
            int arc = 10;

            if (!isEnabled()) {
                g2.setColor(new Color(getBackground().getRed(), getBackground().getGreen(), getBackground().getBlue(), 120));
                g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
            } else if (ROLE_BTN_PRIMARY.equals(role)) {
                Color start = hovered ? p.primaryAccent().brighter() : p.primaryAccent();
                Color end = hovered ? p.highlight() : p.secondaryAccent();
                g2.setPaint(new GradientPaint(0, 0, start, w, h, end));
                g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
            } else {
                Color bg = getBackground();
                if (hovered) {
                    bg = ROLE_BTN_OUTLINE.equals(role)
                            ? new Color(p.primaryAccent().getRed(), p.primaryAccent().getGreen(), p.primaryAccent().getBlue(), 24)
                            : bg.brighter();
                }
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
            }

            if (ROLE_BTN_OUTLINE.equals(role)) {
                g2.setColor(hovered ? p.primaryAccent() : borderColor);
                g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Rounded card panel with subtle soft elevation shadow and 1px themed border.
     */
    private static final class RoundedCardPanel extends JPanel {
        private final int radius;

        RoundedCardPanel(int radius) {
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Palette p = palette();
            int w = getWidth();
            int h = getHeight();

            // Subtle outer elevation shadow
            Color shadow = currentMode == Mode.NIGHT
                    ? new Color(0, 0, 0, 48)
                    : new Color(37, 36, 58, 16);
            g2.setColor(shadow);
            g2.fillRoundRect(2, 3, w - 4, h - 4, radius + 2, radius + 2);

            g2.setColor(p.cardBackground());
            g2.fillRoundRect(0, 0, w - 2, h - 3, radius, radius);
            g2.setColor(p.border());
            g2.drawRoundRect(0, 0, w - 2, h - 3, radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class RoundedPillPanel extends JPanel {
        private final int radius;

        RoundedPillPanel(int radius) {
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Palette p = palette();
            g2.setColor(p.cardBackground());
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.setColor(p.border());
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class AccentBannerPanel extends JPanel {
        private final int radius;

        AccentBannerPanel(int radius) {
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Palette p = palette();
            Color tint = new Color(p.primaryAccent().getRed(), p.primaryAccent().getGreen(), p.primaryAccent().getBlue(), 28);
            Color border = new Color(p.primaryAccent().getRed(), p.primaryAccent().getGreen(), p.primaryAccent().getBlue(), 110);
            g2.setColor(tint);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.setColor(border);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class RoundedLineBorder extends AbstractBorder {
        private final Color color;
        private final int radius;
        private final int thickness;

        RoundedLineBorder(Color color, int radius, int thickness) {
            this.color = color;
            this.radius = radius;
            this.thickness = thickness;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            for (int i = 0; i < thickness; i++) {
                g2.drawRoundRect(x + i, y + i, width - 1 - 2 * i, height - 1 - 2 * i, radius, radius);
            }
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(thickness, thickness, thickness, thickness);
        }
    }

    /**
     * Clean segmented-pill TabbedPaneUI eliminating legacy Metal bevels while preserving standard JTabbedPane behavior.
     */
    private static final class ModernTabbedPaneUI extends BasicTabbedPaneUI {
        @Override
        protected void installDefaults() {
            super.installDefaults();
            tabInsets = new Insets(8, 10, 8, 10);
            selectedTabPadInsets = new Insets(0, 0, 0, 0);
            tabAreaInsets = new Insets(0, 0, 8, 0);
            contentBorderInsets = new Insets(4, 0, 0, 0);
        }

        @Override
        protected int calculateTabWidth(int tabPlacement, int tabIndex, FontMetrics metrics) {
            int count = tabPane.getTabCount();
            int paneWidth = tabPane.getWidth();
            if (count > 0 && paneWidth > 60) {
                return (paneWidth - 8) / count;
            }
            return super.calculateTabWidth(tabPlacement, tabIndex, metrics);
        }

        @Override
        protected void paintTabArea(Graphics g, int tabPlacement, int selectedIndex) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Palette p = palette();
            int barHeight = calculateTabAreaHeight(tabPlacement, runCount, maxTabHeight) - 6;
            g2.setColor(p.inputBackground());
            g2.fillRoundRect(0, 0, tabPane.getWidth() - 1, Math.max(32, barHeight), 10, 10);
            g2.setColor(p.border());
            g2.drawRoundRect(0, 0, tabPane.getWidth() - 1, Math.max(32, barHeight), 10, 10);
            g2.dispose();
            super.paintTabArea(g, tabPlacement, selectedIndex);
        }

        @Override
        protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex,
                                          int x, int y, int w, int h, boolean isSelected) {
            if (!isSelected) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Palette p = palette();
            g2.setPaint(new GradientPaint(x, y, p.primaryAccent(), x + w, y + h, p.secondaryAccent()));
            g2.fillRoundRect(x + 3, y + 3, w - 6, h - 6, 8, 8);
            g2.dispose();
        }

        @Override
        protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex,
                                      int x, int y, int w, int h, boolean isSelected) {
            // No legacy box borders around tabs.
        }

        @Override
        protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
            Palette p = palette();
            g.setColor(p.border());
            int top = calculateTabAreaHeight(tabPlacement, runCount, maxTabHeight) - 2;
            g.drawLine(0, top, tabPane.getWidth(), top);
        }

        @Override
        protected void paintFocusIndicator(Graphics g, int tabPlacement, Rectangle[] rects,
                                           int tabIndex, Rectangle iconRect, Rectangle textRect, boolean isSelected) {
            // Omit dotted focus ring inside modern segmented pill tabs.
        }

        @Override
        protected void paintText(Graphics g, int tabPlacement, Font font, FontMetrics metrics,
                                 int tabIndex, String title, Rectangle textRect, boolean isSelected) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Palette p = palette();
            g2.setFont(isSelected ? FONT_BODY_BOLD : FONT_BODY);
            g2.setColor(isSelected ? Color.WHITE : p.secondaryText());
            g2.drawString(title, textRect.x, textRect.y + metrics.getAscent());
            g2.dispose();
        }
    }

    private static final class ThemedCellRenderer extends DefaultTableCellRenderer {
        private final int alignment;

        ThemedCellRenderer(int alignment) {
            this.alignment = alignment;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, false, row, column);
            Palette p = palette();
            label.setHorizontalAlignment(alignment);
            label.setFont(FONT_BODY);
            label.setForeground(p.primaryText());
            if (isSelected) {
                label.setBackground(p.tableSelectionBackground());
            } else {
                Color alt = currentMode == Mode.NIGHT
                        ? new Color(43, 44, 60)
                        : new Color(248, 248, 255);
                label.setBackground(row % 2 == 1 ? alt : p.cardBackground());
            }
            label.setBorder(BorderFactory.createEmptyBorder(0, 7, 0, 7));
            return label;
        }
    }

    /**
     * Wraps a dashboard overview container in a borderless vertical-only scroll pane whose
     * content tracks the viewport width, preventing nested scrollbars and cramped cards at small heights.
     */
    public static JScrollPane createVerticalOverviewScroll(JPanel content) {
        class ViewportWidthPanel extends JPanel implements Scrollable {
            ViewportWidthPanel() {
                super(new BorderLayout());
                setOpaque(false);
                add(content, BorderLayout.NORTH);
            }

            @Override
            public Dimension getPreferredScrollableViewportSize() {
                return getPreferredSize();
            }

            @Override
            public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
                return 16;
            }

            @Override
            public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
                return Math.max(48, visibleRect.height - 24);
            }

            @Override
            public boolean getScrollableTracksViewportWidth() {
                return true;
            }

            @Override
            public boolean getScrollableTracksViewportHeight() {
                return false;
            }
        }

        ViewportWidthPanel wrapper = new ViewportWidthPanel();
        JScrollPane scroll = new JScrollPane(wrapper);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        markRole(wrapper, ROLE_MAIN_BG);
        markRole(scroll.getViewport(), ROLE_MAIN_BG);
        return scroll;
    }

    private static final class ThemedHeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            Palette p = palette();
            Class<?> colClass = table.getModel().getColumnClass(table.convertColumnIndexToModel(column));
            label.setHorizontalAlignment(Number.class.isAssignableFrom(colClass)
                    ? SwingConstants.CENTER
                    : SwingConstants.LEFT);
            label.setFont(FONT_BODY_BOLD);
            label.setBackground(p.sidebarBackground());
            label.setForeground(p.secondaryText());
            label.setOpaque(true);
            label.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, p.border()),
                    BorderFactory.createEmptyBorder(6, 7, 6, 7)
            ));
            return label;
        }
    }
}
