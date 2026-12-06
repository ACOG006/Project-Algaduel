package algoduel.ui;

import algoduel.checkers.CheckersGame;
import algoduel.checkers.CheckersMove;

import javax.swing.JComponent;
import java.awt.BasicStroke;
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
import java.util.List;

/**
 * The checkers board on the screen. It only DRAWS the game it is given and turns mouse clicks into a
 * chosen CheckersMove; it never changes the game itself (CheckersPanel does that).
 *
 * Click a piece to see where it can go, then click the target square. A multi-jump is chosen step
 * by step: after the first jump the squares of the next jump are shown, and the move is sent
 * when exactly one full move matches the squares clicked.
 */
@SuppressWarnings("serial")
final class CheckersBoardView extends JComponent {

    private static final long serialVersionUID = 1L;

    private static final Color LIGHT = new Color(0xa9c1a0);
    private static final Color DARK = new Color(0x2f5d44);
    private static final int PADDING = 10;

    /** Receives the move that the person chose. */
    interface MoveListener {
        void moveChosen(CheckersMove move);
    }

    private CheckersGame game;
    private int bottomSide;                    // 0: white at the bottom, 1: black at the bottom
    private boolean interactive;
    private int selected = -1;                 // the piece that is being moved
    private final List<Integer> clicked = new ArrayList<>(); // squares already chosen after the piece
    private List<CheckersMove> candidates = List.of();       // moves that still fit the clicks
    private CheckersMove lastMove;
    private MoveListener listener = move -> { };

    CheckersBoardView() {
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                click(squareAt(event.getX(), event.getY()));
            }

            @Override
            public void mouseMoved(MouseEvent event) {
                int square = squareAt(event.getX(), event.getY());
                boolean useful = interactive && square >= 0 && (canMoveFrom(square) || nextSquares().contains(square));
                setCursor(Cursor.getPredefinedCursor(useful ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    void setMoveListener(MoveListener listener) {
        this.listener = listener;
    }

    void setGame(CheckersGame game) {
        this.game = game;
        this.lastMove = null;
        clearSelection();
        repaint();
    }

    void setLastMove(CheckersMove move) {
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
        clicked.clear();
        candidates = List.of();
    }

    // ------------------------------------------------------------------
    // Mouse
    // ------------------------------------------------------------------

    /** True if the piece on the square belongs to the side to move and has a legal move (capture is compulsory). */
    private boolean canMoveFrom(int square) {
        return game != null && !game.legalMovesFrom(square).isEmpty()
                && (game.pieceAt(square) > 0) == game.isWhiteToMove();
    }

    /** The squares the piece may go to next, given the squares clicked so far. */
    private List<Integer> nextSquares() {
        List<Integer> squares = new ArrayList<>();
        for (CheckersMove move : candidates) {
            squares.add(move.path().get(clicked.size() + 1)); // path[0] is the start square
        }
        return squares;
    }

    private void click(int square) {
        if (!interactive || game == null || square < 0) {
            return;
        }
        if (selected >= 0 && nextSquares().contains(square)) {
            clicked.add(square);
            List<CheckersMove> fitting = new ArrayList<>();
            for (CheckersMove move : candidates) {
                if (move.path().get(clicked.size()) == square) {
                    fitting.add(move);
                }
            }
            candidates = fitting;
            CheckersMove done = finishedMove();
            if (done != null) {
                clearSelection();
                repaint();
                listener.moveChosen(done);
                return;
            }
        } else if (canMoveFrom(square)) {
            selected = square;
            clicked.clear();
            candidates = game.legalMovesFrom(square);
        } else {
            clearSelection();
        }
        repaint();
    }

    /** The move whose squares are all clicked. */
    private CheckersMove finishedMove() {
        for (CheckersMove move : candidates) {
            if (move.path().size() == clicked.size() + 1) {
                return move;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Geometry (the same as in the chess board: a1 is bottom left)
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

        int cell = cell();
        int left = left();
        int top = top();

        g2.setColor(Theme.PANEL);
        g2.fillRoundRect(left - 8, top - 8, cell * 8 + 16, cell * 8 + 16, 18, 18);
        g2.setColor(Theme.LINE);
        g2.drawRoundRect(left - 8, top - 8, cell * 8 + 16, cell * 8 + 16, 18, 18);

        for (int square = 0; square < 64; square++) {
            boolean dark = (square % 8 + square / 8) % 2 == 0; // a1 is dark, pieces stay on dark squares
            g2.setColor(dark ? DARK : LIGHT);
            g2.fillRect(left + column(square) * cell, top + row(square) * cell, cell, cell);
        }
        paintCoordinates(g2, left, top, cell);

        if (lastMove != null) {
            for (int square : lastMove.path()) {
                shade(g2, square, new Color(242, 182, 50, 100), left, top, cell);
            }
        }
        if (selected >= 0) {
            shade(g2, selected, new Color(255, 230, 80, 140), left, top, cell);
            for (int square : clicked) {
                shade(g2, square, new Color(255, 230, 80, 90), left, top, cell);
            }
        }
        paintMovablePieces(g2, left, top, cell);

        for (int square = 0; square < 64; square++) {
            int piece = game.pieceAt(square);
            if (piece != 0) {
                paintPiece(g2, piece, left + column(square) * cell + cell / 2.0,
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

    /** A thin gold ring under pieces that may move now, so the person sees where a capture is compulsory. */
    private void paintMovablePieces(Graphics2D g2, int left, int top, int cell) {
        if (!interactive || selected >= 0) {
            return;
        }
        g2.setColor(new Color(242, 182, 50, 150));
        g2.setStroke(new BasicStroke(Math.max(2f, cell / 22f)));
        int ring = (int) (cell * 0.84);
        for (int square = 0; square < 64; square++) {
            if (canMoveFrom(square)) {
                int cx = left + column(square) * cell + cell / 2;
                int cy = top + row(square) * cell + cell / 2;
                g2.drawOval(cx - ring / 2, cy - ring / 2, ring, ring);
            }
        }
    }

    /** One disc; a king has a gold crown mark inside. */
    private void paintPiece(Graphics2D g2, int piece, double cx, double cy, int cell) {
        boolean white = piece > 0;
        double radius = cell * 0.38;
        g2.setColor(new Color(0, 0, 0, 70));
        g2.fillOval((int) (cx - radius), (int) (cy - radius + cell * 0.05), (int) (radius * 2), (int) (radius * 2));
        Color light = white ? new Color(0xfbf6e9) : new Color(0x4a4a4a);
        Color shade = white ? new Color(0xc9bfa4) : new Color(0x151515);
        g2.setPaint(new RadialGradientPaint((float) (cx - radius * 0.3), (float) (cy - radius * 0.35), (float) (radius * 1.4),
                new float[] {0f, 1f}, new Color[] {light, shade}));
        g2.fillOval((int) (cx - radius), (int) (cy - radius), (int) (radius * 2), (int) (radius * 2));
        g2.setColor(white ? new Color(0x8c8368) : Color.BLACK);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawOval((int) (cx - radius), (int) (cy - radius), (int) (radius * 2), (int) (radius * 2));
        double inner = radius * 0.68;
        g2.setColor(white ? new Color(0x8c8368) : new Color(0x6a6a6a));
        g2.drawOval((int) (cx - inner), (int) (cy - inner), (int) (inner * 2), (int) (inner * 2));
        if (Math.abs(piece) == CheckersGame.KING) {
            paintCrown(g2, cx, cy, radius * 0.62);
        }
    }

    private void paintCrown(Graphics2D g2, double cx, double cy, double size) {
        int[] xs = {(int) (cx - size), (int) (cx - size * 0.55), (int) cx, (int) (cx + size * 0.55), (int) (cx + size),
                (int) (cx + size * 0.75), (int) (cx - size * 0.75)};
        int[] ys = {(int) (cy - size * 0.5), (int) (cy + size * 0.05), (int) (cy - size * 0.55), (int) (cy + size * 0.05),
                (int) (cy - size * 0.5), (int) (cy + size * 0.55), (int) (cy + size * 0.55)};
        g2.setColor(Theme.GOLD);
        g2.fillPolygon(xs, ys, xs.length);
        g2.setColor(new Color(0x7a5a10));
        g2.drawPolygon(xs, ys, xs.length);
    }

    /** A dot on every square where the chosen piece can go now; a ring if the move takes a piece. */
    private void paintTargets(Graphics2D g2, int left, int top, int cell) {
        if (selected < 0) {
            return;
        }
        for (int square : nextSquares()) {
            double cx = left + column(square) * cell + cell / 2.0;
            double cy = top + row(square) * cell + cell / 2.0;
            g2.setColor(new Color(20, 40, 28, 170));
            if (candidates.get(0).isCapture()) {
                g2.setStroke(new BasicStroke(Math.max(3f, cell / 12f)));
                int ring = (int) (cell * 0.7);
                g2.drawOval((int) (cx - ring / 2.0), (int) (cy - ring / 2.0), ring, ring);
            } else {
                int dot = (int) (cell * 0.28);
                g2.fillOval((int) (cx - dot / 2.0), (int) (cy - dot / 2.0), dot, dot);
            }
        }
    }
}
