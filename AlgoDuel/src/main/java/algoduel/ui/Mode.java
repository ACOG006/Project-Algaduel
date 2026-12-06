package algoduel.ui;

import algoduel.i18n.I18n;

/** Who plays the two sides of a game. */
public enum Mode {
    BOT_VS_PLAYER("botvsplayer"),
    PLAYER_VS_PLAYER("playervsplayer"),
    BOT_VS_BOT("botvsbot");

    private final String linkId;

    Mode(String linkId) {
        this.linkId = linkId;
    }

    /** Name used in deep links, for example "botvsbot". */
    public String linkId() {
        return linkId;
    }

    /** Name in the current language. Combo boxes show it. */
    @Override
    public String toString() {
        return I18n.t("mode." + linkId);
    }

    /** Reads text like "botvsbot", "bot-vs-bot", "bvb" or "pvp". Throws IllegalArgumentException if unknown. */
    public static Mode parse(String text) {
        String clean = text.toLowerCase().replaceAll("[^a-z]", "");
        return switch (clean) {
            case "botvsplayer", "playervsbot", "bvp", "pvb", "bot" -> BOT_VS_PLAYER;
            case "playervsplayer", "pvp", "player" -> PLAYER_VS_PLAYER;
            case "botvsbot", "bvb" -> BOT_VS_BOT;
            default -> throw new IllegalArgumentException("Unknown mode: " + text);
        };
    }
}
