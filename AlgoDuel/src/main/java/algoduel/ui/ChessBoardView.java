package algoduel.ui;

import algoduel.chess.ChessGame;
import algoduel.chess.Move;
import algoduel.i18n.I18n;

import javax.swing.JComponent;
import javax.swing.JOptionPane;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The chess board on the screen. It only DRAWS the game it is given and turns mouse clicks into a
 * chosen Move; it never changes the game itself (ChessPanel does that).
 * Click a piece to see where it can go, then click the target square.
 */
@SuppressWarnings("serial")
final class ChessBoardView extends JComponent {

    private static final long serialVersionUID = 1L;

    private static final Color LIGHT = new Color(0xa9c1a0);
    private static final Color DARK = new Color(0x2f5d44);
    private static final int PADDING = 10;

    /** Receives the move that the person chose. */
    interface MoveListener {
        void moveChosen(Move move);
    }

    private ChessGame game;
    private int bottomSide;           // 0: white pieces at the bottom, 1: black at the bottom
    private boolean interactive;
    private int selected = -1;
    private List<Move> targets = List.of();
    private Move lastMove;
    private MoveListener listener = move -> { };

    ChessBoardView() {
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                click(squareAt(event.getX(), event.getY()));
            }

            @Override
            public void mouseMoved(MouseEvent event) {
                int square = squareAt(event.getX(), event.getY());
                boolean useful = interactive && square >= 0 && (isOwnPiece(square) || isTarget(square));
                setCursor(Cursor.getPredefinedCursor(useful ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    void setMoveListener(MoveListener listener) {
        this.listener = listener;
    }

    void setGame(ChessGame game) {
        this.game = game;
        this.lastMove = null;
        clearSelection();
        repaint();
    }

    void setLastMove(Move move) {
        this.lastMove = move;
        clearSelection();
        repaint();
    }

    void setBottomSide(int side) {
        this.bottomSide = side;
        repaint();
    }

    void setInteractive(boolean interactive) {
        this.interactive = interactive;
        if (!interactive) {
            clearSelection();
        }
        repaint();
    }

    private void clearSelection() {
        selected = -1;
        targets = List.of();
    }

    // ------------------------------------------------------------------
    // Mouse
    // ------------------------------------------------------------------

    private boolean isOwnPiece(int square) {
        return game != null && game.pieceAt(square) != 0 && (game.pieceAt(square) > 0) == game.isWhiteToMove();
    }

    private boolean isTarget(int square) {
        return targets.stream().anyMatch(move -> move.to() == square);
    }

    private void click(int square) {
        if (!interactive || game == null || square < 0) {
            return;
        }
        if (selected >= 0 && isTarget(square)) {
            Move chosen = chooseAmong(square);
            clearSelection();
            repaint();
            listener.moveChosen(chosen);
        } else if (isOwnPiece(square)) {
            selected = square;
            targets = game.legalMovesFrom(square);
            repaint();
        } else {
            clearSelection();
            repaint();
        }
    }

    /** Usually one move goes to the square. A pawn reaching the last rank has four: ask which piece it becomes. */
    private Move chooseAmong(int square) {
        List<Move> candidates = new ArrayList<>();
        for (Move move : targets) {
            if (move.to() == square) {
                candidates.add(move);
            }
        }
        if (candidates.size() == 1) {
            return candidates.get(0);
        }
        String[] names = {I18n.t("piece.queen"), I18n.t("piece.rook"), I18n.t("piece.bishop"), I18n.t("piece.knight")};
        int[] pieces = {ChessGame.QUEEN, ChessGame.ROOK, ChessGame.BISHOP, ChessGame.KNIGHT};
        int answer = JOptionPane.showOptionDialog(this, I18n.t("chess.promote.text"), I18n.t("chess.promote.title"),
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, names, names[0]);
        int piece = answer >= 0 ? pieces[answer] : ChessGame.QUEEN; // closing the dialog means queen
        for (Move move : candidates) {
            if (move.promotion() == piece) {
                return move;
            }
        }
        return candidates.get(0);
    }

    // ------------------------------------------------------------------
    // Geometry: where is a square on the screen?
    // ------------------------------------------------------------------

    private int cell() {
        return Math.max(8, (Math.min(getWidth(), getHeight()) - 2 * PADDING) / 8);
    }

    private int left() {
        return (getWidth() - cell() * 8) / 2;
    }

    private int top() {
        return (getHeight() - cell() * 8) / 2;
    }

    private int column(int square) {
        return bottomSide == 0 ? square % 8 : 7 - square % 8;
    }

    private int row(int square) {
        return bottomSide == 0 ? 7 - square / 8 : square / 8;
    }

    private int squareAt(int x, int y) {
        int col = (x - left()) / cell();
        int row = (y - top()) / cell();
        if (x < left() || y < top() || col < 0 || col > 7 || row < 0 || row > 7) {
            return -1;
        }
        int file = bottomSide == 0 ? col : 7 - col;
        int rank = bottomSide == 0 ? 7 - row : row;
        return rank * 8 + file;
    }

    // ------------------------------------------------------------------
    // Painting
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        if (game == null) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        int cell = cell();
        int left = left();
        int top = top();

        g2.setColor(Theme.PANEL);
        g2.fillRoundRect(left - 8, top - 8, cell * 8 + 16, cell * 8 + 16, 18, 18);
        g2.setColor(Theme.LINE);
        g2.drawRoundRect(left - 8, top - 8, cell * 8 + 16, cell * 8 + 16, 18, 18);

        for (int square = 0; square < 64; square++) {
            boolean dark = (square % 8 + square / 8) % 2 == 0; // a1 is dark
            g2.setColor(dark ? DARK : LIGHT);
            g2.fillRect(left + column(square) * cell, top + row(square) * cell, cell, cell);
        }
        paintCoordinates(g2, left, top, cell);

        if (lastMove != null) {
            shade(g2, lastMove.from(), new Color(242, 182, 50, 95), left, top, cell);
            shade(g2, lastMove.to(), new Color(242, 182, 50, 130), left, top, cell);
        }
        if (selected >= 0) {
            shade(g2, selected, new Color(255, 230, 80, 140), left, top, cell);
        }
        paintCheck(g2, left, top, cell);

        for (int square = 0; square < 64; square++) {
            int piece = game.pieceAt(square);
            if (piece != 0) {
                PieceArt.draw(g2, piece, left + column(square) * cell + cell / 2.0,
                        top + row(square) * cell + cell / 2.0, cell);
            }
        }
        paintTargets(g2, left, top, cell);
        g2.dispose();
    }

    private void shade(Graphics2D g2, int square, Color color, int left, int top, int cell) {
        g2.setColor(color);
        g2.fillRect(left + column(square) * cell, top + row(square) * cell, cell, cell);
    }

    /** File letters along the bottom edge and rank numbers along the left edge, inside the squares. */
    private void paintCoordinates(Graphics2D g2, int left, int top, int cell) {
        g2.setFont(Theme.font(Font.BOLD, Math.max(9, cell / 6)));
        FontMetrics metrics = g2.getFontMetrics();
        for (int square = 0; square < 64; square++) {
            boolean dark = (square % 8 + square / 8) % 2 == 0;
            g2.setColor(dark ? LIGHT : DARK);
            int x = left + column(square) * cell;
            int y = top + row(square) * cell;
            if (row(square) == 7) {
                String file = String.valueOf((char) ('a' + square % 8));
                g2.drawString(file, x + cell - metrics.stringWidth(file) - 4, y + cell - 4);
            }
            if (column(square) == 0) {
                g2.drawString(String.valueOf(square / 8 + 1), x + 4, y + metrics.getAscent() + 2);
            }
        }
    }

    /** A red glow under the king that is in check. */
    private void paintCheck(Graphics2D g2, int left, int top, int cell) {
        if (!game.inCheck()) {
            return;
        }
        int king = game.isWhiteToMove() ? ChessGame.KING : -ChessGame.KING;
        for (int square = 0; square < 64; square++) {
            if (game.pieceAt(square) == king) {
                float cx = left + column(square) * cell + cell / 2f;
                float cy = top + row(square) * cell + cell / 2f;
                g2.setPaint(new RadialGradientPaint(cx, cy, cell * 0.6f, new float[] {0f, 1f},
                        new Color[] {new Color(239, 68, 68, 230), new Color(239, 68, 68, 0)}));
                g2.fillRect(left + column(square) * cell, top + row(square) * cell, cell, cell);
            }
        }
    }

    /** A dot on an empty target square, a ring on a square where a piece can be taken. */
    private void paintTargets(Graphics2D g2, int left, int top, int cell) {
        Set<Integer> done = new HashSet<>();
        for (Move move : targets) {
            if (!done.add(move.to())) {
                continue;
            }
            double cx = left + column(move.to()) * cell + cell / 2.0;
            double cy = top + row(move.to()) * cell + cell / 2.0;
            g2.setColor(new Color(20, 40, 28, 170));
            if (game.isCapture(move)) {
                g2.setStroke(new java.awt.BasicStroke(Math.max(3f, cell / 12f)));
                int ring = (int) (cell * 0.86);
                g2.drawOval((int) (cx - ring / 2.0), (int) (cy - ring / 2.0), ring, ring);
            } else {
                int dot = (int) (cell * 0.28);
                g2.fillOval((int) (cx - dot / 2.0), (int) (cy - dot / 2.0), dot, dot);
            }
        }
    }
}
