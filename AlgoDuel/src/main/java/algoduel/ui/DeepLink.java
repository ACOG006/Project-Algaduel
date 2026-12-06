package algoduel.ui;

import algoduel.bots.Level;

import java.util.Objects;

/**
 * A deep link says exactly which game window to open and how to start it.
 * Text form:  algoduel://chess?mode=botvsbot&level=master
 * Short forms also work: "chess", "checkers?mode=pvp".
 * Defaults: mode = Bot vs Player, level = Pro.
 *
 * Pressing a game card on the home screen builds a DeepLink and gives it to GameLauncher.
 * The same text can be given to the program on the command line.
 */
public record DeepLink(GameType game, Mode mode, Level level) {

    public static final String SCHEME = "algoduel";

    public DeepLink {
        Objects.requireNonNull(game, "game");
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(level, "level");
    }

    /** Opens a game with the default mode and level. */
    public static DeepLink of(GameType game) {
        return new DeepLink(game, Mode.BOT_VS_PLAYER, Level.PRO);
    }

    /** Reads link text. Throws IllegalArgumentException if the text is not a valid link. */
    public static DeepLink parse(String text) {
        String rest = text.trim();
        int schemeEnd = rest.indexOf("://");
        if (schemeEnd >= 0) {
            if (!rest.substring(0, schemeEnd).equalsIgnoreCase(SCHEME)) {
                throw new IllegalArgumentException("Unknown link scheme: " + rest.substring(0, schemeEnd));
            }
            rest = rest.substring(schemeEnd + 3);
        }
        String query = "";
        int questionMark = rest.indexOf('?');
        if (questionMark >= 0) {
            query = rest.substring(questionMark + 1);
            rest = rest.substring(0, questionMark);
        }
        String gameText = rest.replace("/", "");
        GameType game = GameType.fromId(gameText)
                .orElseThrow(() -> new IllegalArgumentException("Unknown game: " + gameText));

        Mode mode = Mode.BOT_VS_PLAYER;
        Level level = Level.PRO;
        for (String pair : query.split("&")) {
            if (pair.isBlank()) {
                continue;
            }
            String[] keyValue = pair.split("=", 2);
            if (keyValue.length != 2) {
                throw new IllegalArgumentException("Bad link parameter: " + pair);
            }
            switch (keyValue[0].toLowerCase()) {
                case "mode" -> mode = Mode.parse(keyValue[1]);
                case "level" -> level = Level.parse(keyValue[1]);
                default -> throw new IllegalArgumentException("Unknown link parameter: " + keyValue[0]);
            }
        }
        return new DeepLink(game, mode, level);
    }

    /** The full link text, for example "algoduel://chess?mode=botvsbot&level=master". */
    public String toUri() {
        return SCHEME + "://" + game.id() + "?mode=" + mode.linkId() + "&level=" + level.name().toLowerCase();
    }
}
