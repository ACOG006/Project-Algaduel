package algoduel.i18n;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the three languages: Kazakh, Russian and English. */
class I18nTest {

    @AfterEach
    void backToEnglish() {
        I18n.setLanguage(I18n.Lang.EN);
    }

    @Test
    void exactlyThreeLanguages() {
        assertEquals(3, I18n.Lang.values().length);
    }

    @Test
    void everyLanguageHasTheSameKeysAsEnglish() {
        for (I18n.Lang lang : I18n.Lang.values()) {
            assertEquals(I18n.keys(I18n.Lang.EN), I18n.keys(lang), "keys differ in " + lang);
        }
    }

    @Test
    void noTextIsEmpty() {
        for (I18n.Lang lang : I18n.Lang.values()) {
            for (String key : I18n.keys(lang)) {
                assertFalse(I18n.text(lang, key, "x", "x", "x").isBlank(), key + " is empty in " + lang);
            }
        }
    }

    @Test
    void placeholdersAreTheSameInAllLanguages() {
        for (String key : I18n.keys(I18n.Lang.EN)) {
            for (I18n.Lang lang : I18n.Lang.values()) {
                for (int i = 0; i < 3; i++) {
                    assertEquals(usesArgument(I18n.Lang.EN, key, i), usesArgument(lang, key, i),
                            "argument {" + i + "} of " + key + " differs in " + lang);
                }
            }
        }
    }

    /** Tells if the text uses the i-th argument, by giving unique values and looking for them. */
    private static boolean usesArgument(I18n.Lang lang, String key, int index) {
        return I18n.text(lang, key, "@@0@@", "@@1@@", "@@2@@").contains("@@" + index + "@@");
    }

    @Test
    void textsAreTranslated() {
        assertEquals("Chess", I18n.text(I18n.Lang.EN, "game.chess.title"));
        assertEquals("Шахматы", I18n.text(I18n.Lang.RU, "game.chess.title"));
        assertEquals("Шахмат", I18n.text(I18n.Lang.KK, "game.chess.title"));
    }

    @Test
    void argumentsAreFilledIn() {
        assertTrue(I18n.text(I18n.Lang.EN, "chess.mate", "White").contains("White"));
    }

    @Test
    void missingKeyIsVisible() {
        assertEquals("!no.such.key", I18n.t("no.such.key"));
    }

    @Test
    void listenersAreToldAboutLanguageChange() {
        AtomicInteger calls = new AtomicInteger();
        Runnable listener = calls::incrementAndGet;
        I18n.addListener(listener);
        I18n.setLanguage(I18n.Lang.KK);
        I18n.removeListener(listener);
        I18n.setLanguage(I18n.Lang.RU);
        assertEquals(1, calls.get());
        assertEquals(I18n.Lang.RU, I18n.current());
    }
}
