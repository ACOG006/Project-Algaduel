package algoduel.ui;

import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.EnumMap;
import java.util.Map;
 
/**
 * Deep linking: turns a DeepLink into an open game window.
 * If the game is already open, its window is brought to the front and restarted with the new settings,
 * so the same game never opens twice. Call from the Swing thread.
 */
public final class GameLauncher {

    private static final Map<GameType, GameWindow> OPEN = new EnumMap<>(GameType.class);
    private static GameWindow lanWindow; // the open network game, if any

    private GameLauncher() {
    }

    public static void open(DeepLink link) {
        GameType type = link.game();
        GameWindow existing = OPEN.get(type);
        if (existing != null) {
            existing.panel().applyLink(link);
            existing.setState(java.awt.Frame.NORMAL);
            existing.toFront();
            return;
        }
        GameWindow window = new GameWindow(type, createPanel(link));
        OPEN.put(type, window);
        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                window.panel().dispose(); // stop the clock and forget bots that are still thinking
                window.dispose();
                OPEN.remove(type);
            }
        });
        window.setVisible(true);
    }

    /**
     * Opens a game against a person on another computer. Only one network game at a time: if one is
     * still open, the new connection is closed and false is returned. Call from the Swing thread.
     */
    static boolean openNetwork(NetworkGame network) {
        if (lanWindow != null) {
            network.session().close();
            return false;
        }
        AbstractGamePanel panel = switch (network.game()) {
            case CHESS -> new ChessPanel(network);
            case CHECKERS -> new CheckersPanel(network);
        };
        GameWindow window = new GameWindow(network.game(), panel);
        lanWindow = window;
        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                panel.dispose(); // closes the connection
                window.dispose();
                lanWindow = null;
            }
        });
        window.setVisible(true);
        return true;
    }

    /** Builds the game screen for a link (also used by tests and screenshots, which have no window). */
    static AbstractGamePanel createPanel(DeepLink link) {
        return switch (link.game()) {
            case CHESS -> new ChessPanel(link);
            case CHECKERS -> new CheckersPanel(link);
        };
    }
}
