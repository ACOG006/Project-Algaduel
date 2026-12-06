package algoduel.chess;

import algoduel.bots.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the chess bots and their levels. */
class ChessBotTest {

    private static final String KIWIPETE =
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1";

    /** Plays one full game (at most maxPlies half-moves). Returns +1 white wins, -1 black wins, 0 otherwise. */
    private static int play(ChessBot white, ChessBot black, int maxPlies) {
        ChessGame game = ChessGame.start();
        for (int ply = 0; ply < maxPlies; ply++) {
            if (game.status() != ChessGame.Status.ONGOING) {
                break;
            }
            ChessBot bot = game.isWhiteToMove() ? white : black;
            game.play(bot.chooseMove(game)); // play() throws if the bot cheats
        }
        if (game.status() == ChessGame.Status.CHECKMATE) {
            return game.isWhiteToMove() ? -1 : 1;
        }
        return 0;
    }

    @Test
    void everyLevelReturnsALegalMove() {
        for (Level level : Level.values()) {
            for (String fen : new String[] {ChessGame.START_FEN, KIWIPETE}) {
                ChessGame game = ChessGame.fromFen(fen);
                Move move = new ChessBot(level, 1).chooseMove(game);
                assertTrue(game.legalMoves().contains(move), level + " played an illegal move " + move);
            }
        }
    }

    @Test
    void botDoesNotChangeTheGameItIsGiven() {
        ChessGame game = ChessGame.fromFen(KIWIPETE);
        String before = game.notation(game.legalMoves().get(0));
        new ChessBot(Level.MASTER, 1).chooseMove(game);
        assertEquals(48, game.legalMoves().size());
        assertEquals(before, game.notation(game.legalMoves().get(0)));
    }

    @Test
    void noMoveAvailableGivesNull() {
        ChessGame mated = ChessGame.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1"); // stalemate
        assertEquals(null, new ChessBot(Level.NEWBIE, 1).chooseMove(mated));
    }

    @Test
    void masterAndGrandmasterFindMateInOne() {
        // white plays Qa8 mate
        ChessGame game = ChessGame.fromFen("6k1/5ppp/8/8/8/8/8/Q3K3 w - - 0 1");
        for (Level level : new Level[] {Level.MASTER, Level.GRANDMASTER}) {
            assertEquals("a1a8", new ChessBot(level, 5).chooseMove(game).toString(), level.toString());
        }
    }

    @Test
    void proTakesAFreeQueen() {
        // the black queen on d5 hangs to the pawn on e4
        ChessGame game = ChessGame.fromFen("4k3/8/8/3q4/4P3/8/8/4K3 w - - 0 1");
        assertEquals("e4d5", new ChessBot(Level.PRO, 3).chooseMove(game).toString());
        assertEquals("e4d5", new ChessBot(Level.MASTER, 3).chooseMove(game).toString());
    }

    @Test
    void grandmasterDoesNotHangItsQueen() {
        // moving the queen to d4 or h5 would lose it to the pawn or bishop; it must keep it safe
        ChessGame game = ChessGame.fromFen("4k3/8/2p5/8/8/8/3Q4/4K3 w - - 0 1");
        Move move = new ChessBot(Level.GRANDMASTER, 3).chooseMove(game);
        ChessGame after = game.copy();
        after.play(move);
        boolean queenLost = after.legalMoves().stream().anyMatch(reply -> reply.to() == move.to()
                && after.pieceAt(reply.from()) != 0 && Math.abs(after.pieceAt(reply.to())) == ChessGame.QUEEN);
        assertTrue(!queenLost, "queen can be captured after " + move);
    }

    @Test
    void grandmasterAnswersInAboutTwoSeconds() {
        long start = System.nanoTime();
        new ChessBot(Level.GRANDMASTER, 1).chooseMove(ChessGame.fromFen(KIWIPETE));
        long millis = (System.nanoTime() - start) / 1_000_000;
        assertTrue(millis < 3500, "took " + millis + " ms");
    }

    @Test
    void proBeatsNewbieOverSeveralGames() {
        int proPoints = 0;
        for (int game = 0; game < 6; game++) {
            ChessBot pro = new ChessBot(Level.PRO, 100 + game);
            ChessBot newbie = new ChessBot(Level.NEWBIE, 200 + game);
            boolean proIsWhite = game % 2 == 0;
            int result = proIsWhite ? play(pro, newbie, 160) : -play(newbie, pro, 160);
            proPoints += result;
        }
        assertTrue(proPoints > 0, "pro should win more than it loses, but points were " + proPoints);
    }
}
