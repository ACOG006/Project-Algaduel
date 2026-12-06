package algoduel.bots;

import algoduel.i18n.I18n;

/**
 * Bot strength levels, from the strongest to the weakest.
 * The same four levels are used for every game (chess and checkers).
 * Names and descriptions come from the language files, so they follow the chosen language.
 */
public enum Level {
    GRANDMASTER, MASTER, PRO, NEWBIE;

    /** Name in the current language, for example "Master", "Мастер" or "Шебер". */
    public String label() {
        return I18n.t("level." + name());
    }

    public String description() {
        return I18n.t("level.desc." + name());
    }

    /** Combo boxes show the label. */
    @Override
    public String toString() {
        return label();
    }

    /** Reads a level from its English id: "master", "Grandmaster" or "gm" (deep links do not depend on the language). */
    public static Level parse(String text) {
        String clean = text.trim().toLowerCase();
        if (clean.equals("gm")) {
            return GRANDMASTER;
        }
        for (Level level : values()) {
            if (level.name().toLowerCase().equals(clean)) {
                return level;
            }
        }
        throw new IllegalArgumentException("Unknown level: " + text);
    }
}
