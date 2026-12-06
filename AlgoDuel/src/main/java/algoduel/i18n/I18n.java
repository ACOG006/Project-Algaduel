package algoduel.i18n;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;
import java.util.prefs.Preferences;

/**
 * The three languages of the app: Kazakh, Russian and English.
 * All texts live in UTF-8 files (src/main/resources/algoduel/messages_xx.properties).
 * t("key") gives the text in the current language, t("key", a, b) fills {0}, {1}.
 * Screens register a listener to redraw their texts when the language is changed.
 */
public final class I18n {

    /** A language: code of its file, its own name, and the short name for the language buttons. */
    public enum Lang {
        KK("kk", "Қазақша", "ҚАЗ"),
        RU("ru", "Русский", "РУС"),
        EN("en", "English", "ENG");

        private final String code;
        private final String nativeName;
        private final String shortName;

        Lang(String code, String nativeName, String shortName) {
            this.code = code;
            this.nativeName = nativeName;
            this.shortName = shortName;
        }

        public String code() {
            return code;
        }

        public String nativeName() {
            return nativeName;
        }

        public String shortName() {
            return shortName;
        }
    }

    private static final String PREFERENCE_KEY = "language";
    private static final Map<Lang, Properties> TEXTS = new EnumMap<>(Lang.class);
    private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();
    private static volatile Lang current = Lang.EN;

    private I18n() {
    }

    /** Language the person chose last time, otherwise the language of the computer, otherwise English. */
    public static Lang startLanguage() {
        try {
            String saved = Preferences.userNodeForPackage(I18n.class).get(PREFERENCE_KEY, "");
            for (Lang lang : Lang.values()) {
                if (lang.code.equals(saved)) {
                    return lang;
                }
            }
        } catch (RuntimeException e) {
            // no preference storage on this computer: use the computer's language below
        }
        String system = Locale.getDefault().getLanguage();
        for (Lang lang : Lang.values()) {
            if (lang.code.equals(system)) {
                return lang;
            }
        }
        return Lang.EN;
    }

    public static Lang current() {
        return current;
    }

    /** Changes the language and tells every screen to redraw its texts. */
    public static void setLanguage(Lang lang) {
        if (lang == current) {
            return;
        }
        current = lang;
        for (Runnable listener : LISTENERS) {
            listener.run();
        }
    }

    /** Saves the language, so the app starts with it next time. */
    public static void remember(Lang lang) {
        try {
            Preferences.userNodeForPackage(I18n.class).put(PREFERENCE_KEY, lang.code);
        } catch (RuntimeException e) {
            // not saving is not a problem
        }
    }

    public static void addListener(Runnable listener) {
        LISTENERS.add(listener);
    }

    public static void removeListener(Runnable listener) {
        LISTENERS.remove(listener);
    }

    /** Text of a key in the current language. A missing key shows as "!key" so it is easy to find. */
    public static String t(String key, Object... arguments) {
        return text(current, key, arguments);
    }

    /** Text of a key in a given language (used by the tests). */
    public static String text(Lang lang, String key, Object... arguments) {
        String pattern = load(lang).getProperty(key);
        if (pattern == null) {
            return "!" + key;
        }
        return arguments.length == 0 ? pattern : new MessageFormat(pattern, Locale.ROOT).format(arguments);
    }

    /** All keys of a language (used by the tests). */
    public static java.util.Set<String> keys(Lang lang) {
        return load(lang).stringPropertyNames();
    }

    private static synchronized Properties load(Lang lang) {
        Properties texts = TEXTS.get(lang);
        if (texts == null) {
            texts = new Properties();
            String path = "/algoduel/messages_" + lang.code + ".properties";
            try (InputStream stream = I18n.class.getResourceAsStream(path)) {
                if (stream == null) {
                    throw new IllegalStateException("Missing language file " + path);
                }
                texts.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read language file " + path, e);
            }
            TEXTS.put(lang, texts);
        }
        return texts;
    }
}
