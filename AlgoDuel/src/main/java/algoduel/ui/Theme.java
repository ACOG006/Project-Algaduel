package algoduel.ui;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import javax.swing.plaf.ColorUIResource;

/** Colours, fonts and small helpers for the dark "emerald and gold" look. */
final class Theme {

    static final Color BG = new Color(0x0b1410);
    static final Color PANEL = new Color(0x12221a);
    static final Color PANEL_ALT = new Color(0x172c21);
    static final Color LINE = new Color(0x25402f);
    static final Color GOLD = new Color(0xf2b632);
    static final Color GREEN = new Color(0x22c55e);
    static final Color GREEN_DARK = new Color(0x15803d);
    static final Color TEXT = new Color(0xeaf3ec);
    static final Color MUTED = new Color(0x8ea797);

    private Theme() {
    }

    /** Sets the default colours of Swing parts that we do not paint ourselves (dialogs, combo boxes, scroll bars). */
    static void install() {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        ColorUIResource panel = new ColorUIResource(PANEL);
        ColorUIResource alt = new ColorUIResource(PANEL_ALT);
        ColorUIResource text = new ColorUIResource(TEXT);
        UIManager.put("Panel.background", panel);
        UIManager.put("OptionPane.background", panel);
        UIManager.put("OptionPane.messageForeground", text);
        UIManager.put("OptionPane.foreground", text);
        UIManager.put("Label.foreground", text);
        UIManager.put("Button.disabledText", new ColorUIResource(MUTED));
        UIManager.put("ComboBox.background", alt);
        UIManager.put("ComboBox.foreground", text);
        UIManager.put("ComboBox.selectionBackground", new ColorUIResource(GREEN_DARK));
        UIManager.put("ComboBox.selectionForeground", text);
        UIManager.put("ComboBox.buttonBackground", alt);
        UIManager.put("ComboBox.buttonShadow", alt);
        UIManager.put("ComboBox.buttonDarkShadow", new ColorUIResource(LINE));
        UIManager.put("ComboBox.buttonHighlight", alt);
        UIManager.put("ComboBox.disabledBackground", alt);
        UIManager.put("ScrollBar.thumb", new ColorUIResource(LINE));
        UIManager.put("ScrollBar.track", panel);
        UIManager.put("ScrollBar.thumbShadow", new ColorUIResource(LINE));
        UIManager.put("ScrollBar.thumbHighlight", new ColorUIResource(LINE));
        UIManager.put("ScrollBar.thumbDarkShadow", new ColorUIResource(LINE));
    }

    static Font font(int style, int size) {
        return new Font(Font.SANS_SERIF, style, size);
    }

    static JLabel label(String text, int style, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font(style, size));
        label.setForeground(color);
        return label;
    }

    /** A rounded button. The primary one is green, the others are dark. */
    static JButton button(String text, boolean primary) {
        JButton button = new JButton(text) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color base = primary ? GREEN_DARK : PANEL_ALT;
                if (!isEnabled()) {
                    base = new Color(0x15241c);
                } else if (getModel().isPressed()) {
                    base = base.darker();
                } else if (getModel().isRollover()) {
                    base = primary ? GREEN : LINE;
                }
                g2.setColor(base);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.setColor(primary && isEnabled() ? GREEN : LINE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setOpaque(false);
        button.setRolloverEnabled(true);
        button.setForeground(TEXT);
        button.setFont(font(Font.BOLD, 12));
        button.setMargin(new Insets(8, 14, 8, 14));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    /** Dark colours and a readable drop-down list for a combo box. */
    static <T> JComboBox<T> style(JComboBox<T> box) {
        box.setBackground(PANEL_ALT);
        box.setForeground(TEXT);
        box.setFont(font(Font.PLAIN, 12));
        box.setFocusable(false);
        box.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                setBackground(selected ? GREEN_DARK : PANEL_ALT);
                setForeground(TEXT);
                setBorder(new EmptyBorder(4, 8, 4, 8));
                return this;
            }
        });
        return box;
    }
}
