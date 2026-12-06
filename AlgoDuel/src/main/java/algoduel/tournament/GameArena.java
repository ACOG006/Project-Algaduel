package algoduel.tournament;

import algoduel.bots.GameBot;
import algoduel.bots.Level;
import algoduel.engine.GameResult;
import algoduel.history.GameRecord;
import algoduel.log.GameLogger;

import java.util.ArrayList;
import java.util.List;

/**
 * Template method: plays one complete game between two bots. The loop is the same for every
 * game; a subclass (ChessArena, CheckersArena) only says how its own game works.
 *
 * @param <G> the game (rules model)
 * @param <M> its move type
 */
public abstract class GameArena<G, M> {

    /** Safety limit so a game can never last forever. A game that reaches it is a draw. */
    public static final int MAX_PLIES = 300;

    /** Short name stored in the history file, for example "chess". */
    public abstract String name();

    protected abstract G newGame();

    protected abstract G copy(G game);

    protected abstract GameBot<G, M> createBot(Level level, long seed, double timeFactor);

    protected abstract List<M> legalMoves(G game);

    protected abstract boolean whiteToMove(G game);

    /** True when the game has ended (win or draw). */
    protected abstract boolean isOver(G game);

    /** Result of a finished game. */
    protected abstract GameResult resultOf(G game);

    /** The move as text for the history (this must be called BEFORE the move is played). */
    protected abstract String notation(G game, M move);

    protected abstract void play(G game, M move);

    /**
     * Plays a game. A bot that returns an illegal move (or crashes) loses at once.
     * The bots get a copy of the game, never the real one.
     */
    public final GameRecord play(Level whiteLevel, Level blackLevel, long seed, double timeFactor) {
        G game = newGame();
        GameBot<G, M> white = createBot(whiteLevel, seed, timeFactor);
        GameBot<G, M> black = createBot(blackLevel, seed + 1, timeFactor);
        List<String> moves = new ArrayList<>();
        GameResult forced = null;

        while (!isOver(game) && moves.size() < MAX_PLIES) {
            boolean whiteMoves = whiteToMove(game);
            M move;
            try {
                move = (whiteMoves ? white : black).chooseMove(copy(game));
            } catch (RuntimeException e) {
                move = null; // a crash counts as an illegal move
            }
            if (move == null || !legalMoves(game).contains(move)) {
                GameLogger.getInstance().log(name() + ": " + (whiteMoves ? "white" : "black") + " bot forfeits");
                forced = whiteMoves ? GameResult.BLACK_WINS : GameResult.WHITE_WINS;
                break;
            }
            moves.add(notation(game, move));
            play(game, move);
        }

        GameResult result = forced != null ? forced : isOver(game) ? resultOf(game) : GameResult.DRAW;
        return new GameRecord(name(), whiteLevel.name(), blackLevel.name(), result, moves);
    }
}
