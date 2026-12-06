package algoduel.ui;

import algoduel.bots.Level;
import algoduel.checkers.CheckersBot;
import algoduel.checkers.CheckersGame;
import algoduel.checkers.CheckersMove;
import algoduel.i18n.I18n;

import java.util.concurrent.Callable;

/** The checkers game screen: rules model + board + the shared panel with modes, clocks and steps. */
@SuppressWarnings("serial")
final class CheckersPanel extends AbstractGamePanel {

    private static final long serialVersionUID = 1L;

    private final CheckersBoardView board = new CheckersBoardView();
    private CheckersGame game = CheckersGame.start();

    CheckersPanel(DeepLink link) {
        super(GameType.CHECKERS);
        wireBoard();
        applyLink(link);
    }

    /** A game against a person on another computer (local network). */
    CheckersPanel(NetworkGame network) {
        super(GameType.CHECKERS, network);
        wireBoard();
        startNewGame();
        startNetwork();
    }

    private void wireBoard() {
        board.setMoveListener(move -> stepPlayed(playMove(move), move.toString()));
        installBoard(board);
    }

    /** Plays a move on the model, updates the board and returns the text for the step list. */
    private String playMove(CheckersMove move) {
        game.play(move);
        board.setLastMove(move);
        return move.toString();
    }

    @Override
    protected void resetModel() {
        game = CheckersGame.start();
        board.setGame(game);
    }

    @Override
    protected int sideToMove() {
        return game.isWhiteToMove() ? 0 : 1;
    }

    @Override
    protected boolean isGameOver() {
        return game.status() != CheckersGame.Status.ONGOING;
    }

    @Override
    protected String gameOverText() {
        return switch (game.status()) {
            case NO_MOVES -> I18n.t("checkers.nomoves", sideName(game.isWhiteToMove() ? 1 : 0));
            case DRAW_KINGS -> I18n.t("checkers.kings");
            case DRAW_REPETITION -> I18n.t("result.repetition");
            case ONGOING -> "";
        };
    }

    @Override
    protected Callable<Object> botTask(Level level) {
        CheckersGame copy = game.copy(); // the bot thinks on its own copy
        CheckersBot bot = new CheckersBot(level, System.nanoTime());
        return () -> bot.chooseMove(copy);
    }

    @Override
    protected String playBotMove(Object move) {
        return playMove((CheckersMove) move);
    }

    @Override
    protected String playRemoteMove(String wire) {
        return playMove(game.move(wire)); // throws if the move is not legal
    }

    @Override
    protected void setBoardInteractive(boolean interactive) {
        board.setInteractive(interactive);
    }

    @Override
    protected void setBoardOrientation(int bottomSide) {
        board.setBottomSide(bottomSide);
    }

    /** The bot takes a draw after move 15 if the material is equal or it is behind. */
    @Override
    protected boolean botAcceptsDraw() {
        int botView = -CheckersBot.evaluate(game); // the person offering is the side to move
        return stepCount() >= 30 && botView <= 30;
    }

    @Override
    protected boolean pairSteps() {
        return true;
    }
}
