package algoduel.checkers;

import algoduel.chess.Move;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Boundary tests for the Russian checkers rules.
 * Positions are written as pieces with their squares: "wc3" = white man on c3, "Wd4" = white king on d4,
 * "b.." = black man, "B.." = black king.
 */
class CheckersGameTest {

    private static CheckersGame position(boolean whiteToMove, String... pieces) {
        char[][] grid = new char[8][8];
        for (char[] row : grid) {
            java.util.Arrays.fill(row, '.');
        }
        for (String piece : pieces) {
            grid[7 - (piece.charAt(2) - '1')][piece.charAt(1) - 'a'] = piece.charAt(0);
        }
        String[] rows = new String[8];
        for (int i = 0; i < 8; i++) {
            rows[i] = new String(grid[i]);
        }
        return CheckersGame.fromRows(whiteToMove, rows);
    }

    private static List<String> names(CheckersGame game) {
        return game.legalMoves().stream().map(CheckersMove::toString).sorted().toList();
    }

    private static int sq(String name) {
        return Move.square(name);
    }

    private static long perft(CheckersGame game, int depth) {
        if (depth == 0) {
            return 1;
        }
        long total = 0;
        for (CheckersMove move : game.legalMoves()) {
            CheckersGame next = game.copy();
            next.playQuick(move);
            total += perft(next, depth - 1);
        }
        return total;
    }

    // ---------------- start position ----------------

    @Test
    void startPositionHasTwelveMenEach() {
        CheckersGame game = CheckersGame.start();
        assertEquals(12, game.count(true, false));
        assertEquals(12, game.count(false, false));
        assertEquals(0, game.count(true, true));
        assertTrue(game.isWhiteToMove());
        assertEquals(CheckersGame.Status.ONGOING, game.status());
        assertEquals(CheckersGame.MAN, game.pieceAt(sq("a1")));
        assertEquals(-CheckersGame.MAN, game.pieceAt(sq("h8")));
        assertEquals(0, game.pieceAt(sq("b4")));
    }

    @Test
    void startPositionHasSevenMoves() {
        assertEquals(List.of("a3-b4", "c3-b4", "c3-d4", "e3-d4", "e3-f4", "g3-f4", "g3-h4"), names(CheckersGame.start()));
    }

    @Test
    void perftOfTheStartPosition() {
        CheckersGame game = CheckersGame.start();
        assertEquals(7L, perft(game, 1));
        assertEquals(49L, perft(game, 2));
        assertEquals(302L, perft(game, 3));
        assertEquals(1469L, perft(game, 4));
        assertEquals(7482L, perft(game, 5)); // checked with an independent men-only implementation
    }

    // ---------------- quiet moves ----------------

    @Test
    void manMovesOneSquareForward() {
        assertEquals(List.of("c3-b4", "c3-d4"), names(position(true, "wc3", "bh8")));
    }

    @Test
    void manOnTheEdgeHasOnlyOneMove() {
        assertEquals(List.of("a3-b4"), names(position(true, "wa3", "bh8")));
    }

    @Test
    void blackMenMoveDown() {
        assertEquals(List.of("d6-c5", "d6-e5"), names(position(false, "bd6", "wa1")));
    }

    @Test
    void blockedManCannotMove() {
        // the man on a3 is blocked by a friendly man on b4
        assertEquals(List.of("b4-a5", "b4-c5"), names(position(true, "wa3", "wb4", "bh8")));
    }

    @Test
    void kingMovesAlongTheWholeDiagonal() {
        assertEquals(13, position(true, "Wd4", "bh2").legalMoves().size());
    }

    @Test
    void kingIsStoppedByFriendlyPiece() {
        // king on a1, own man on c3: the king can only go to b2
        assertEquals(List.of("a1-b2", "c3-b4", "c3-d4"), names(position(true, "Wa1", "wc3", "bh8")));
    }

    // ---------------- capturing ----------------

    @Test
    void manCapturesForward() {
        assertEquals(List.of("c3:e5"), names(position(true, "wc3", "bd4")));
    }

    @Test
    void manCapturesBackward() {
        assertEquals(List.of("d4:b2"), names(position(true, "wd4", "bc3")));
    }

    @Test
    void capturingIsCompulsory() {
        // g3 could move quietly, but c3 must capture d4
        assertEquals(List.of("c3:e5"), names(position(true, "wc3", "wg3", "bd4")));
    }

    @Test
    void noCaptureWhenTheSquareBehindIsTaken() {
        CheckersGame game = position(true, "wc3", "bd4", "be5");
        assertEquals(List.of("c3-b4"), names(game));
    }

    @Test
    void noCaptureOverTheEdge() {
        // the black man on a1 stands on the edge: nothing can be jumped over it
        assertEquals(List.of("b2-a3", "b2-c3"), names(position(true, "wb2", "ba1")));
    }

    @Test
    void manCannotCaptureItsOwnPieces() {
        // c3 is blocked on d4 by its own man and can only go to b4; d4 itself has two moves
        assertEquals(List.of("c3-b4", "d4-c5", "d4-e5"), names(position(true, "wc3", "wd4", "bh8")));
    }

    @Test
    void multiJumpWithAMan() {
        CheckersGame game = position(true, "wc3", "bd4", "bf6");
        assertEquals(List.of("c3:e5:g7"), names(game));
        CheckersMove move = game.legalMoves().get(0);
        assertEquals(List.of(sq("d4"), sq("f6")), move.captured());
    }

    @Test
    void multiJumpMustBePlayedToTheEnd() {
        // after c3:e5 the man must go on: there is no move that stops on e5
        assertFalse(names(position(true, "wc3", "bd4", "bf6")).contains("c3:e5"));
    }

    @Test
    void multiJumpWithTwoDirectionsGivesTwoMoves() {
        // from e5 the man can go on over d6 or over f6
        CheckersGame game = position(true, "wc3", "bd4", "bd6", "bf6");
        assertEquals(List.of("c3:e5:c7", "c3:e5:g7"), names(game));
    }

    @Test
    void capturedPiecesAreRemovedAfterTheMove() {
        CheckersGame game = position(true, "wc3", "bd4", "bh8");
        game.play(game.move("c3:e5"));
        assertEquals(0, game.pieceAt(sq("d4")));
        assertEquals(0, game.pieceAt(sq("c3")));
        assertEquals(CheckersGame.MAN, game.pieceAt(sq("e5")));
        assertFalse(game.isWhiteToMove());
    }

    @Test
    void aPieceCannotBeJumpedTwiceInOneMove() {
        // the man goes round a square of four black men and ends on its own start square.
        // It can go round in two directions, and it never jumps the first piece a second time.
        CheckersGame game = position(true, "wc3", "bd4", "bd6", "bb6", "bb4");
        assertEquals(List.of("c3:a5:c7:e5:c3", "c3:e5:c7:a5:c3"), names(game));
        for (CheckersMove move : game.legalMoves()) {
            assertEquals(4, move.captured().size());
        }
    }

    // ---------------- kings ----------------

    @Test
    void kingCapturesFromADistanceAndMayLandOnAnyFreeSquareBehind() {
        assertEquals(List.of("a1:e5", "a1:f6", "a1:g7", "a1:h8"), names(position(true, "Wa1", "bd4")));
    }

    @Test
    void kingCannotJumpTwoPiecesStandingTogether() {
        assertTrue(names(position(true, "Wa1", "bd4", "be5")).stream().noneMatch(m -> m.contains(":")));
    }

    @Test
    void kingMustLandWhereItCanCaptureAgain() {
        // landing on f6 allows the next capture over g5, so f6 is compulsory
        assertEquals(List.of("a1:f6:h4"), names(position(true, "Wa1", "bd4", "bg5")));
    }

    @Test
    void manBecomesKingOnTheLastRank() {
        CheckersGame game = position(true, "wa7", "bh2");
        game.play(game.move("a7-b8"));
        assertEquals(CheckersGame.KING, game.pieceAt(sq("b8")));
    }

    @Test
    void blackManBecomesKingOnRankOne() {
        CheckersGame game = position(false, "bb2", "wh8");
        game.play(game.move("b2-a1"));
        assertEquals(-CheckersGame.KING, game.pieceAt(sq("a1")));
    }

    @Test
    void manThatReachesTheLastRankByCapturingBecomesAKing() {
        CheckersGame game = position(true, "wf6", "bg7");
        game.play(game.move("f6:h8"));
        assertEquals(CheckersGame.KING, game.pieceAt(sq("h8")));
    }

    @Test
    void manCrownedInTheMiddleOfACaptureContinuesAsAKing() {
        // b6 jumps c7 and lands on d8 (crowned); as a king it takes f6 from a distance
        CheckersGame game = position(true, "wb6", "bc7", "bf6");
        assertEquals(List.of("b6:d8:g5", "b6:d8:h4"), names(game));
        game.play(game.move("b6:d8:g5"));
        assertEquals(CheckersGame.KING, game.pieceAt(sq("g5")));
    }

    // ---------------- end of the game ----------------

    @Test
    void sideWithoutPiecesLoses() {
        assertEquals(CheckersGame.Status.NO_MOVES, position(false, "wc3").status());
    }

    @Test
    void blockedSideLoses() {
        // the black man on b2 cannot move (a1 and c1 are taken) and cannot capture over the edge
        assertEquals(CheckersGame.Status.NO_MOVES, position(false, "bb2", "wa1", "wc1").status());
    }

    @Test
    void sameStatusIsOngoingWhenMovesExist() {
        assertEquals(CheckersGame.Status.ONGOING, position(true, "wc3", "bh8").status());
    }

    @Test
    void threefoldRepetitionIsADraw() {
        CheckersGame game = position(true, "Wa1", "Bh2");
        for (int round = 0; round < 2; round++) {
            game.play(game.move("a1-b2"));
            game.play(game.move("h2-g1"));
            game.play(game.move("b2-a1"));
            game.play(game.move("g1-h2"));
        }
        assertEquals(CheckersGame.Status.DRAW_REPETITION, game.status());
    }

    @Test
    void gamesWithOnlyKingsAlwaysEnd() {
        for (long seed = 1; seed <= 20; seed++) {
            Random random = new Random(seed);
            CheckersGame game = position(true, "Wa1", "Wc1", "Bh8", "Bf8");
            int plies = 0;
            while (game.status() == CheckersGame.Status.ONGOING && plies < 3000) {
                List<CheckersMove> moves = game.legalMoves();
                game.play(moves.get(random.nextInt(moves.size())));
                plies++;
            }
            assertTrue(game.status() != CheckersGame.Status.ONGOING, "seed " + seed + " did not end");
        }
    }

    @Test
    void randomGamesFromTheStartKeepTheRules() {
        for (long seed = 1; seed <= 30; seed++) {
            Random random = new Random(seed);
            CheckersGame game = CheckersGame.start();
            int plies = 0;
            while (game.status() == CheckersGame.Status.ONGOING && plies < 2000) {
                List<CheckersMove> moves = game.legalMoves();
                boolean anyCapture = moves.stream().anyMatch(CheckersMove::isCapture);
                boolean allCaptures = moves.stream().allMatch(CheckersMove::isCapture);
                assertEquals(anyCapture, allCaptures, "captures must be compulsory");
                game.play(moves.get(random.nextInt(moves.size())));
                int total = game.count(true, false) + game.count(true, true) + game.count(false, false) + game.count(false, true);
                assertTrue(total <= 24 && total >= 0);
                plies++;
            }
            assertTrue(plies < 2000, "seed " + seed + " did not end");
        }
    }

    // ---------------- input checks ----------------

    @Test
    void illegalMoveIsRejectedAndNothingChanges() {
        CheckersGame game = CheckersGame.start();
        assertThrows(IllegalArgumentException.class, () -> game.move("a3-a4"));
        assertThrows(IllegalArgumentException.class, () -> game.play(new CheckersMove(List.of(sq("a3"), sq("a4")), List.of())));
        assertEquals(7, game.legalMoves().size());
        assertTrue(game.isWhiteToMove());
    }

    @Test
    void positionBuilderRejectsBadInput() {
        assertThrows(IllegalArgumentException.class, () -> CheckersGame.fromRows(true, "........"));
        assertThrows(IllegalArgumentException.class, () -> position(true, "wb1")); // b1 is a light square
        assertThrows(IllegalArgumentException.class, () -> CheckersGame.fromRows(true,
                "x.......", "........", "........", "........", "........", "........", "........", "........"));
    }

    @Test
    void copyDoesNotChangeTheOriginal() {
        CheckersGame original = CheckersGame.start();
        CheckersGame copy = original.copy();
        copy.play(copy.move("c3-d4"));
        assertTrue(original.isWhiteToMove());
        assertEquals(CheckersGame.MAN, original.pieceAt(sq("c3")));
        assertEquals(0, copy.pieceAt(sq("c3")));
    }

    @Test
    void moveTextUsesDashForQuietMovesAndColonForCaptures() {
        assertEquals("c3-d4", CheckersGame.start().move("c3-d4").toString());
        assertEquals("c3:e5:g7", position(true, "wc3", "bd4", "bf6").legalMoves().get(0).toString());
    }
}
