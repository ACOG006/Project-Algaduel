package algoduel.ui;

import algoduel.bots.Level;
import algoduel.chess.ChessBot;
import algoduel.chess.ChessGame;
import algoduel.chess.Move;
import algoduel.i18n.I18n;

import java.util.concurrent.Callable;

/** The chess game screen: rules model + board + the shared panel with modes, clocks and steps. */
@SuppressWarnings("serial")
final class ChessPanel extends AbstractGamePanel {

    private static final long serialVersionUID = 1L;

    private final ChessBoardView board = new ChessBoardView();
    private ChessGame game = ChessGame.start();

    ChessPanel(DeepLink link) {
        super(GameType.CHESS);
        wireBoard();
        applyLink(link);
    }

    /** A game against a person on another computer (local network). */
    ChessPanel(NetworkGame network) {
        super(GameType.CHESS, network);
        wireBoard();
        startNewGame();
        startNetwork();
    }

    private void wireBoard() {
        board.setMoveListener(move -> stepPlayed(playMove(move), move.toString()));
        installBoard(board);
    }

    /** Plays a move on the model, updates the board and returns the text for the step list. */
    private String playMove(Move move) {
        String text = game.notation(move); // must be asked BEFORE the move is played
        game.play(move);
        board.setLastMove(move);
        return text;
    }

    @Override
    protected void resetModel() {
        game = ChessGame.start();
        board.setGame(game);
    }

    @Override
    protected int sideToMove() {
        return game.isWhiteToMove() ? 0 : 1;
    }

    @Override
    protected boolean isGameOver() {
        return game.status() != ChessGame.Status.ONGOING;
    }

    @Override
    protected String gameOverText() {
        return switch (game.status()) {
            case CHECKMATE -> I18n.t("chess.mate", sideName(game.isWhiteToMove() ? 1 : 0));
            case STALEMATE -> I18n.t("chess.stalemate");
            case DRAW_FIFTY_MOVES -> I18n.t("chess.fifty");
            case DRAW_MATERIAL -> I18n.t("chess.material");
            case DRAW_REPETITION -> I18n.t("result.repetition");
            case ONGOING -> "";
        };
    }

    @Override
    protected Callable<Object> botTask(Level level) {
        ChessGame copy = game.copy(); // the bot thinks on its own copy
        ChessBot bot = new ChessBot(level, System.nanoTime());
        return () -> bot.chooseMove(copy);
    }

    @Override
    protected String playBotMove(Object move) {
        return playMove((Move) move);
    }

    @Override
    protected String playRemoteMove(String wire) {
        Move move = Move.parse(wire);
        if (!game.legalMoves().contains(move)) {
            throw new IllegalArgumentException("Illegal move " + wire);
        }
        return playMove(move);
    }

    @Override
    protected void setBoardInteractive(boolean interactive) {
        board.setInteractive(interactive);
    }

    @Override
    protected void setBoardOrientation(int bottomSide) {
        board.setBottomSide(bottomSide);
    }

    /** The bot takes a draw after move 15 if it does not stand better than a quarter of a pawn. */
    @Override
    protected boolean botAcceptsDraw() {
        int botView = -ChessBot.evaluate(game); // the person offering is the side to move
        return stepCount() >= 30 && botView <= 25;
    }

    @Override
    protected boolean pairSteps() {
        return true;
    }
}
