package algoduel.ui;

import algoduel.i18n.I18n;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.Desktop;

/**
 * Starts the AlgoDuel desktop app (Swing, no web page).
 *
 *   java -jar algoduel.jar                                   opens the home menu
 *   java -jar algoduel.jar algoduel://chess?mode=botvsbot    opens the menu and straight away the chess window
 *   java -jar algoduel.jar checkers                          short form of a deep link
 */
public final class AlgoDuelApp {

    private AlgoDuelApp() {
    }

    public static void main(String[] args) {
        Theme.install();
        I18n.setLanguage(I18n.startLanguage()); // the language used last time
        SwingUtilities.invokeLater(() -> {
            listenForSystemLinks();
            new HomeFrame().setVisible(true);
            for (String argument : args) {
                openLink(argument);
            }
        });
    }

    /** Opens a game from link text. A wrong link shows a message and changes nothing. */
    private static void openLink(String text) {
        try {
            GameLauncher.open(DeepLink.parse(text));
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(null, I18n.t("dialog.link.error", e.getMessage()),
                    I18n.t("dialog.link.title"), JOptionPane.WARNING_MESSAGE);
        }
    }

    /** On systems that hand "algoduel://..." links to a running program (macOS), open them as deep links too. */
    private static void listenForSystemLinks() {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.APP_OPEN_URI)) {
            Desktop.getDesktop().setOpenURIHandler(event -> SwingUtilities.invokeLater(() -> openLink(event.getURI().toString())));
        }
    }
}
