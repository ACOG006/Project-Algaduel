package algoduel.checkers;

import algoduel.bots.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the checkers bots and their levels. */
class CheckersBotTest {

    /** Plays one game. Returns +1 white wins, -1 black wins, 0 draw or too long. */
    private static int play(CheckersBot white, CheckersBot black, int maxPlies) {
        CheckersGame game = CheckersGame.start();
        for (int ply = 0; ply < maxPlies && game.status() == CheckersGame.Status.ONGOING; ply++) {
            CheckersBot bot = game.isWhiteToMove() ? white : black;
            game.play(bot.chooseMove(game)); // play() throws if the bot cheats
        }
        if (game.status() == CheckersGame.Status.NO_MOVES) {
            return game.isWhiteToMove() ? -1 : 1;
        }
        return 0;
    }

    @Test
    void everyLevelReturnsALegalMove() {
        for (Level level : Level.values()) {
            CheckersGame game = CheckersGame.start();
            CheckersMove move = new CheckersBot(level, 1, 0.05).chooseMove(game);
            assertTrue(game.legalMoves().contains(move), level + " played an illegal move " + move);
        }
    }

    @Test
    void botDoesNotChangeTheGameItIsGiven() {
        CheckersGame game = CheckersGame.start();
        new CheckersBot(Level.MASTER, 1, 0.05).chooseMove(game);
        assertEquals(7, game.legalMoves().size());
        assertEquals(12, game.count(true, false));
    }

    @Test
    void noMoveAvailableGivesNull() {
        CheckersGame lost = CheckersGame.fromRows(true, "........", "........", "........", "........",
                "........", "........", "........", "........"); // white has no pieces
        assertNull(new CheckersBot(Level.NEWBIE, 1).chooseMove(lost));
    }

    @Test
    void compulsoryCaptureIsAlwaysChosen() {
        CheckersGame game = CheckersGame.fromRows(true, "........", "........", "........", "....b...",
                "...w....", "........", "........", "........");
        for (Level level : Level.values()) {
            CheckersMove move = new CheckersBot(level, 3, 0.05).chooseMove(game);
            assertTrue(move.isCapture(), level + " ignored the compulsory capture");
        }
    }

    @Test
    void sameSeedGivesSameMove() {
        CheckersGame game = CheckersGame.start();
        CheckersMove first = new CheckersBot(Level.PRO, 7).chooseMove(game);
        CheckersMove second = new CheckersBot(Level.PRO, 7).chooseMove(game);
        assertEquals(first, second);
    }

    @Test
    void proBeatsNewbieInMostGames() {
        int proPoints = 0;
        for (int i = 0; i < 4; i++) {
            CheckersBot pro = new CheckersBot(Level.PRO, 10 + i);
            CheckersBot newbie = new CheckersBot(Level.NEWBIE, 20 + i);
            proPoints += i % 2 == 0 ? play(pro, newbie, 200) : -play(newbie, pro, 200);
        }
        assertTrue(proPoints >= 1, "Pro should win more than it loses against Newbie, points: " + proPoints);
    }
}
