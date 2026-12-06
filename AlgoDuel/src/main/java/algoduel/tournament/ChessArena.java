package algoduel.tournament;

import algoduel.bots.BotFactory;
import algoduel.bots.GameBot;
import algoduel.bots.Level;
import algoduel.chess.ChessGame;
import algoduel.chess.Move;
import algoduel.engine.GameResult;

import java.util.List;

/** Chess for the tournament. */
public final class ChessArena extends GameArena<ChessGame, Move> {

    @Override
    public String name() {
        return "chess";
    }

    @Override
    protected ChessGame newGame() {
        return ChessGame.start();
    }

    @Override
    protected ChessGame copy(ChessGame game) {
        return game.copy();
    }

    @Override
    protected GameBot<ChessGame, Move> createBot(Level level, long seed, double timeFactor) {
        return BotFactory.chess(level, seed, timeFactor);
    }

    @Override
    protected List<Move> legalMoves(ChessGame game) {
        return game.legalMoves();
    }

    @Override
    protected boolean whiteToMove(ChessGame game) {
        return game.isWhiteToMove();
    }

    @Override
    protected boolean isOver(ChessGame game) {
        return game.status() != ChessGame.Status.ONGOING;
    }

    @Override
    protected GameResult resultOf(ChessGame game) {
        if (game.status() == ChessGame.Status.CHECKMATE) {
            return game.isWhiteToMove() ? GameResult.BLACK_WINS : GameResult.WHITE_WINS; // the side to move is mated
        }
        return GameResult.DRAW;
    }

    @Override
    protected String notation(ChessGame game, Move move) {
        return game.notation(move);
    }

    @Override
    protected void play(ChessGame game, Move move) {
        game.play(move);
    }
}
