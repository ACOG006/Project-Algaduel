package algoduel.bots;

import algoduel.checkers.CheckersBot;
import algoduel.checkers.CheckersGame;
import algoduel.checkers.CheckersMove;
import algoduel.chess.ChessBot;
import algoduel.chess.ChessGame;
import algoduel.chess.Move;

/**
 * Factory pattern: creates the bot for a game and a level.
 * A NEW bot is created for every game, so bots never share state between threads.
 */
public final class BotFactory {

    private BotFactory() {
    }

    /** @param timeFactor 1.0 = normal thinking time, smaller = faster and weaker (used by the arena) */
    public static GameBot<ChessGame, Move> chess(Level level, long seed, double timeFactor) {
        return new ChessBot(level, seed, timeFactor);
    }

    public static GameBot<CheckersGame, CheckersMove> checkers(Level level, long seed, double timeFactor) {
        return new CheckersBot(level, seed, timeFactor);
    }
}
