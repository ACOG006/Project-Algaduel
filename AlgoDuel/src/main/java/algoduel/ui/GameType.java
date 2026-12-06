package algoduel.ui;

import algoduel.i18n.I18n;

import java.util.Optional;

/** The two games of the platform. Both are playable. */
public enum GameType {
    CHESS("chess"),
    CHECKERS("checkers");

    private final String id;

    GameType(String id) {
        this.id = id;
    }

    /** Short name used in deep links, for example "chess". */
    public String id() {
        return id;
    }

    /** Name in the current language. */
    public String title() {
        return I18n.t("game." + id + ".title");
    }

    /** Combo boxes show the name in the current language. */
    @Override
    public String toString() {
        return title();
    }

    /** One short line under the name, in the current language. */
    public String subtitle() {
        return I18n.t("game." + id + ".sub");
    }

    /** Finds a game by its link id. "draughts" is accepted as a second name for checkers. */
    public static Optional<GameType> fromId(String text) {
        String clean = text.trim().toLowerCase();
        if (clean.equals("draughts")) {
            return Optional.of(CHECKERS);
        }
        for (GameType type : values()) {
            if (type.id.equals(clean)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
