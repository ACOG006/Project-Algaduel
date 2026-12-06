package algoduel.ui;

import algoduel.i18n.I18n;

import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.EnumMap;
import java.util.Map;

/** Three small buttons (ҚАЗ, РУС, ENG). The one of the current language is gold. Pressing one changes the whole app. */
@SuppressWarnings("serial")
final class LanguageBar extends JPanel {

    private static final long serialVersionUID = 1L;

    private final Map<I18n.Lang, JButton> buttons = new EnumMap<>(I18n.Lang.class);
    private final Runnable listener = this::highlightCurrent;

    LanguageBar() {
        super(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        setOpaque(false);
        for (I18n.Lang lang : I18n.Lang.values()) {
            JButton button = new JButton(lang.shortName());
            button.setContentAreaFilled(false);
            button.setBorderPainted(false);
            button.setFocusPainted(false);
            button.setFont(Theme.font(Font.BOLD, 12));
            button.setToolTipText(lang.nativeName());
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            button.addActionListener(event -> {
                I18n.remember(lang);
                I18n.setLanguage(lang);
            });
            buttons.put(lang, button);
            add(button);
        }
        highlightCurrent();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        I18n.addListener(listener); // follow language changes made anywhere else
        highlightCurrent();
    }

    @Override
    public void removeNotify() {
        I18n.removeListener(listener);
        super.removeNotify();
    }

    private void highlightCurrent() {
        for (Map.Entry<I18n.Lang, JButton> entry : buttons.entrySet()) {
            Color color = entry.getKey() == I18n.current() ? Theme.GOLD : Theme.MUTED;
            entry.getValue().setForeground(color);
        }
    }
}
