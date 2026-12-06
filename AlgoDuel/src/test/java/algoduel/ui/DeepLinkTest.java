package algoduel.ui;

import algoduel.bots.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for deep links, modes and levels. */
class DeepLinkTest {

    @Test
    void fullLinkIsParsed() {
        DeepLink link = DeepLink.parse("algoduel://chess?mode=botvsbot&level=master");
        assertEquals(GameType.CHESS, link.game());
        assertEquals(Mode.BOT_VS_BOT, link.mode());
        assertEquals(Level.MASTER, link.level());
    }

    @Test
    void shortLinkUsesDefaults() {
        DeepLink link = DeepLink.parse("chess");
        assertEquals(Mode.BOT_VS_PLAYER, link.mode());
        assertEquals(Level.PRO, link.level());
        assertEquals(DeepLink.of(GameType.CHESS), link);
    }

    @Test
    void checkersHasTwoNamesAndModeAliases() {
        assertEquals(GameType.CHECKERS, DeepLink.parse("draughts").game());
        assertEquals(Mode.PLAYER_VS_PLAYER, DeepLink.parse("checkers?mode=pvp").mode());
        assertEquals(Mode.BOT_VS_BOT, DeepLink.parse("chess?mode=Bot-vs-Bot").mode());
        assertEquals(Level.GRANDMASTER, DeepLink.parse("chess?level=gm").level());
    }

    @Test
    void uriRoundTrip() {
        for (GameType game : GameType.values()) {
            for (Mode mode : Mode.values()) {
                for (Level level : Level.values()) {
                    DeepLink link = new DeepLink(game, mode, level);
                    assertEquals(link, DeepLink.parse(link.toUri()));
                }
            }
        }
    }

    @Test
    void badLinksAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> DeepLink.parse("poker"));
        assertThrows(IllegalArgumentException.class, () -> DeepLink.parse("http://chess"));
        assertThrows(IllegalArgumentException.class, () -> DeepLink.parse("chess?mode=teamgame"));
        assertThrows(IllegalArgumentException.class, () -> DeepLink.parse("chess?level=god"));
        assertThrows(IllegalArgumentException.class, () -> DeepLink.parse("chess?colour=white"));
        assertThrows(IllegalArgumentException.class, () -> DeepLink.parse("chess?mode"));
    }

    @Test
    void removedGamesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> DeepLink.parse("togyz"));
        assertThrows(IllegalArgumentException.class, () -> DeepLink.parse("backgammon"));
        assertEquals(2, GameType.values().length);
    }

    @Test
    void levelsAreListedFromStrongestToWeakest() {
        assertEquals(Level.GRANDMASTER, Level.values()[0]);
        assertEquals(Level.NEWBIE, Level.values()[3]);
        assertEquals(Level.GRANDMASTER, Level.parse("Grandmaster"));
    }
}
