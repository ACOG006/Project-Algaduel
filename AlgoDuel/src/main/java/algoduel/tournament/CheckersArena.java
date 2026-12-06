package algoduel.tournament;

import algoduel.bots.BotFactory;
import algoduel.bots.GameBot;
import algoduel.bots.Level;
import algoduel.checkers.CheckersGame;
import algoduel.checkers.CheckersMove;
import algoduel.engine.GameResult;

import java.util.List;

/** Checkers for the tournament. */
public final class CheckersArena extends GameArena<CheckersGame, CheckersMove> {

    @Override
    public String name() {
        return "checkers";
    }

    @Override
    protected CheckersGame newGame() {
        return CheckersGame.start();
    }

    @Override
    protected CheckersGame copy(CheckersGame game) {
        return game.copy();
    }

    @Override
    protected GameBot<CheckersGame, CheckersMove> createBot(Level level, long seed, double timeFactor) {
        return BotFactory.checkers(level, seed, timeFactor);
    }

    @Override
    protected List<CheckersMove> legalMoves(CheckersGame game) {
        return game.legalMoves();
    }

    @Override
    protected boolean whiteToMove(CheckersGame game) {
        return game.isWhiteToMove();
    }

    @Override
    protected boolean isOver(CheckersGame game) {
        return game.status() != CheckersGame.Status.ONGOING;
    }

    @Override
    protected GameResult resultOf(CheckersGame game) {
        if (game.status() == CheckersGame.Status.NO_MOVES) {
            return game.isWhiteToMove() ? GameResult.BLACK_WINS : GameResult.WHITE_WINS; // the side to move cannot move
        }
        return GameResult.DRAW;
    }

    @Override
    protected String notation(CheckersGame game, CheckersMove move) {
        return move.toString();
    }

    @Override
    protected void play(CheckersGame game, CheckersMove move) {
        game.play(move);
    }
}
