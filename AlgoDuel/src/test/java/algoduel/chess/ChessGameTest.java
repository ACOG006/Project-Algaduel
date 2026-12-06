package algoduel.chess;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the chess rules. The perft numbers are the well known reference values for these positions. */
class ChessGameTest {

    private static final String KIWIPETE =
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1";
    private static final String ENDGAME_3 = "8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1";

    /** Counts all move paths of a given length. A wrong rule anywhere changes this number. */
    private static long perft(ChessGame game, int depth) {
        if (depth == 0) {
            return 1;
        }
        long total = 0;
        for (Move move : game.legalMoves()) {
            ChessGame next = game.copy();
            next.playQuick(move);
            total += perft(next, depth - 1);
        }
        return total;
    }

    private static ChessGame played(String fen, String... moves) {
        ChessGame game = ChessGame.fromFen(fen);
        for (String move : moves) {
            game.play(Move.parse(move));
        }
        return game;
    }

    // ---------------- perft: counts of all possible move paths ----------------

    @Test
    void perftStartPosition() {
        ChessGame game = ChessGame.start();
        assertEquals(20L, perft(game, 1));
        assertEquals(400L, perft(game, 2));
        assertEquals(8902L, perft(game, 3));
        assertEquals(197281L, perft(game, 4));
    }

    @Test
    void perftKiwipeteCastlingAndPins() {
        ChessGame game = ChessGame.fromFen(KIWIPETE);
        assertEquals(48L, perft(game, 1));
        assertEquals(2039L, perft(game, 2));
        assertEquals(97862L, perft(game, 3));
    }

    @Test
    void perftEnPassantAndDiscoveredChecks() {
        ChessGame game = ChessGame.fromFen(ENDGAME_3);
        assertEquals(14L, perft(game, 1));
        assertEquals(191L, perft(game, 2));
        assertEquals(2812L, perft(game, 3));
        assertEquals(43238L, perft(game, 4));
    }

    @Test
    void perftPromotions() {
        ChessGame game = ChessGame.fromFen("n1n5/PPPk4/8/8/8/8/4Kppp/5N1N b - - 0 1");
        assertEquals(24L, perft(game, 1));
        assertEquals(496L, perft(game, 2));
        assertEquals(9483L, perft(game, 3));
    }

    // ---------------- special moves ----------------

    @Test
    void castlingBothSidesMovesTheRook() {
        ChessGame game = ChessGame.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1");
        game.play(Move.parse("e1g1"));
        assertEquals(ChessGame.ROOK, game.pieceAt(Move.square("f1")));
        assertEquals(ChessGame.KING, game.pieceAt(Move.square("g1")));
        assertEquals(0, game.pieceAt(Move.square("h1")));
        game.play(Move.parse("e8c8"));
        assertEquals(-ChessGame.ROOK, game.pieceAt(Move.square("d8")));
        assertEquals(-ChessGame.KING, game.pieceAt(Move.square("c8")));
        assertEquals(0, game.pieceAt(Move.square("a8")));
    }

    @Test
    void cannotCastleThroughAnAttackedSquare() {
        // the black rook on f8 attacks f1
        ChessGame game = ChessGame.fromFen("5r1k/8/8/8/8/8/8/R3K2R w KQ - 0 1");
        assertFalse(game.legalMoves().contains(Move.parse("e1g1")));
        assertTrue(game.legalMoves().contains(Move.parse("e1c1")));
    }

    @Test
    void cannotCastleOutOfCheck() {
        ChessGame game = ChessGame.fromFen("4r2k/8/8/8/8/8/8/R3K2R w KQ - 0 1");
        assertTrue(game.inCheck());
        assertFalse(game.legalMoves().contains(Move.parse("e1g1")));
        assertFalse(game.legalMoves().contains(Move.parse("e1c1")));
    }

    @Test
    void castlingRightIsLostAfterTheKingMovedAway() {
        ChessGame game = ChessGame.fromFen("4k3/8/8/8/8/8/8/R3K2R w KQ - 0 1");
        game.play(Move.parse("e1e2"));
        game.play(Move.parse("e8e7"));
        game.play(Move.parse("e2e1"));
        game.play(Move.parse("e7e8"));
        assertFalse(game.legalMoves().contains(Move.parse("e1g1")));
    }

    @Test
    void enPassantRemovesTheCapturedPawn() {
        ChessGame game = played(ChessGame.START_FEN, "e2e4", "a7a6", "e4e5", "d7d5");
        assertTrue(game.legalMoves().contains(Move.parse("e5d6")));
        game.play(Move.parse("e5d6"));
        assertEquals(0, game.pieceAt(Move.square("d5")));
        assertEquals(ChessGame.PAWN, game.pieceAt(Move.square("d6")));
    }

    @Test
    void enPassantIsOnlyPossibleRightAfterTheDoubleStep() {
        ChessGame game = played(ChessGame.START_FEN, "e2e4", "a7a6", "e4e5", "d7d5", "h2h3", "a6a5");
        assertFalse(game.legalMoves().contains(Move.parse("e5d6")));
    }

    @Test
    void pawnPromotionOffersFourPieces() {
        ChessGame game = ChessGame.fromFen("8/P6k/8/8/8/8/8/K7 w - - 0 1");
        List<Move> moves = game.legalMovesFrom(Move.square("a7"));
        assertEquals(4, moves.size());
        game.play(Move.parse("a7a8q"));
        assertEquals(ChessGame.QUEEN, game.pieceAt(Move.square("a8")));
    }

    // ---------------- check, mate, draws ----------------

    @Test
    void foolsMateIsCheckmate() {
        ChessGame game = played(ChessGame.START_FEN, "f2f3", "e7e5", "g2g4", "d8h4");
        assertEquals(ChessGame.Status.CHECKMATE, game.status());
        assertTrue(game.isWhiteToMove()); // for CHECKMATE the side to move is the loser: WHITE lost
    }

    @Test
    void stalemateIsADraw() {
        ChessGame game = ChessGame.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1");
        assertFalse(game.inCheck());
        assertEquals(ChessGame.Status.STALEMATE, game.status());
    }

    @Test
    void kingAgainstKingIsADrawByMaterial() {
        assertEquals(ChessGame.Status.DRAW_MATERIAL, ChessGame.fromFen("8/8/4k3/8/8/3K4/8/8 w - - 0 1").status());
        assertEquals(ChessGame.Status.DRAW_MATERIAL, ChessGame.fromFen("8/8/4k3/8/8/3KB3/8/8 w - - 0 1").status());
        assertEquals(ChessGame.Status.ONGOING, ChessGame.fromFen("8/8/4k3/8/8/3KP3/8/8 w - - 0 1").status());
    }

    @Test
    void fiftyMoveRule() {
        assertEquals(ChessGame.Status.DRAW_FIFTY_MOVES,
                ChessGame.fromFen("4k3/8/8/8/8/8/R7/4K3 w - - 100 80").status());
        assertEquals(ChessGame.Status.ONGOING,
                ChessGame.fromFen("4k3/8/8/8/8/8/R7/4K3 w - - 99 80").status());
    }

    @Test
    void threefoldRepetition() {
        ChessGame game = ChessGame.fromFen("4k3/8/8/8/8/8/R7/4K3 w - - 0 1");
        String[] shuffle = {"a2a3", "e8d8", "a3a2", "d8e8"};
        for (int round = 0; round < 2; round++) {
            for (String move : shuffle) {
                game.play(Move.parse(move));
            }
        }
        assertEquals(ChessGame.Status.DRAW_REPETITION, game.status()); // start position seen 3 times
    }

    @Test
    void aPinnedPieceCannotLeaveTheLine() {
        // the bishop on e2 is pinned to the king by the rook on e8
        ChessGame game = ChessGame.fromFen("4r2k/8/8/8/8/8/4B3/4K3 w - - 0 1");
        assertTrue(game.legalMovesFrom(Move.square("e2")).isEmpty());
    }

    // ---------------- input checks and text ----------------

    @Test
    void illegalMoveIsRejectedAndNothingChanges() {
        ChessGame game = ChessGame.start();
        assertThrows(IllegalArgumentException.class, () -> game.play(Move.parse("e2e5")));
        assertThrows(IllegalArgumentException.class, () -> game.play(Move.parse("e7e5"))); // not black's turn
        assertEquals(20, game.legalMoves().size());
        assertTrue(game.isWhiteToMove());
    }

    @Test
    void badFenIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> ChessGame.fromFen("nonsense"));
        assertThrows(IllegalArgumentException.class, () -> ChessGame.fromFen("8/8/8/8/8/8/8 w - -"));
        assertThrows(IllegalArgumentException.class, () -> ChessGame.fromFen("9/8/8/8/8/8/8/8 w - -"));
        assertThrows(IllegalArgumentException.class, () -> ChessGame.fromFen("8/8/8/8/8/8/8/8 x - -"));
    }

    @Test
    void moveTextRoundTrip() {
        assertEquals("e2e4", Move.parse("e2e4").toString());
        assertEquals("e7e8q", Move.parse("e7e8q").toString());
        assertEquals(0, Move.square("a1"));
        assertEquals(63, Move.square("h8"));
        assertThrows(IllegalArgumentException.class, () -> Move.parse("e9e4"));
        assertThrows(IllegalArgumentException.class, () -> Move.parse("e2"));
    }

    @Test
    void notationShowsCaptureCastlingCheckAndMate() {
        ChessGame game = ChessGame.start();
        assertEquals("Ng1-f3", game.notation(Move.parse("g1f3")));
        assertEquals("e2-e4", game.notation(Move.parse("e2e4")));

        ChessGame castle = ChessGame.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1");
        assertEquals("O-O", castle.notation(Move.parse("e1g1")));
        assertEquals("O-O-O", castle.notation(Move.parse("e1c1")));

        ChessGame capture = played(ChessGame.START_FEN, "e2e4", "d7d5");
        assertEquals("e4xd5", capture.notation(Move.parse("e4d5")));

        ChessGame mate = played(ChessGame.START_FEN, "f2f3", "e7e5", "g2g4");
        assertEquals("Qd8-h4#", mate.notation(Move.parse("d8h4")));

        ChessGame check = ChessGame.fromFen("4k3/8/8/8/8/8/8/R3K3 w - - 0 1");
        assertEquals("Ra1-a8+", check.notation(Move.parse("a1a8")));
    }

    @Test
    void copyDoesNotChangeTheOriginal() {
        ChessGame original = ChessGame.start();
        ChessGame copy = original.copy();
        copy.play(Move.parse("e2e4"));
        assertTrue(original.isWhiteToMove());
        assertEquals(0, original.pieceAt(Move.square("e4")));
        assertEquals(ChessGame.PAWN, copy.pieceAt(Move.square("e4")));
    }

    @Test
    void legalCapturesAreExactlyTheCapturingLegalMoves() {
        ChessGame game = ChessGame.fromFen(KIWIPETE);
        long expected = game.legalMoves().stream().filter(game::isCapture).count();
        assertEquals(expected, (long) game.legalCaptures().size());
        assertTrue(expected > 0);
    }
}
