package algoduel.ui;

import algoduel.i18n.I18n;

import javax.swing.JFrame;
import java.awt.Dimension;

/** The separate window ("the next app") that holds one game screen. */
final class GameWindow extends JFrame {

    private static final long serialVersionUID = 1L;

    private final GameType type;
    private final AbstractGamePanel panel;
    private final Runnable languageListener = this::updateTitle;

    GameWindow(GameType type, AbstractGamePanel panel) {
        this.type = type;
        this.panel = panel;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        add(panel);
        panel.setPreferredSize(new Dimension(1120, 740));
        pack();
        setMinimumSize(new Dimension(900, 640));
        setLocationRelativeTo(null);
        updateTitle();
        I18n.addListener(languageListener); // the window title follows the language
    }

    private void updateTitle() {
        setTitle(I18n.t("app.title") + " - " + type.title());
    }

    @Override
    public void dispose() {
        I18n.removeListener(languageListener);
        super.dispose();
    }

    AbstractGamePanel panel() {
        return panel;
    }
}
