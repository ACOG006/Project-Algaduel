package algoduel.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;

/** Small pictures for the game cards on the home screen, drawn with Java2D (no image files needed). */
final class GameArt {

    private GameArt() {
    }

    /** Paints the picture of a game into the rectangle (0, 0, w, h). */
    static void paint(Graphics2D g2, GameType type, int w, int h) {
        switch (type) {
            case CHESS -> chess(g2, w, h);
            case CHECKERS -> checkers(g2, w, h);
        }
    }

    private static void chess(Graphics2D g2, int w, int h) {
        g2.setPaint(new GradientPaint(0, 0, new Color(0x0f2a1d), 0, h, new Color(0x08140e)));
        g2.fillRect(0, 0, w, h);
        int cell = Math.min(w / 7, h / 4);
        int left = (w - cell * 6) / 2;
        int top = (h - cell * 4) / 2;
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 6; col++) {
                g2.setColor((row + col) % 2 == 0 ? new Color(0xa9c1a0) : new Color(0x2f5d44));
                g2.fillRect(left + col * cell, top + row * cell, cell, cell);
            }
        }
        PieceArt.draw(g2, 6, left + 1.5 * cell, top + 2.5 * cell, cell);   // white king
        PieceArt.draw(g2, 5, left + 2.5 * cell, top + 1.5 * cell, cell);   // white queen
        PieceArt.draw(g2, -2, left + 4.5 * cell, top + 1.5 * cell, cell);  // black knight
        PieceArt.draw(g2, -1, left + 3.5 * cell, top + 2.5 * cell, cell);  // black pawn
    }

    private static void checkers(Graphics2D g2, int w, int h) {
        g2.setPaint(new GradientPaint(0, 0, new Color(0x0f2a1d), 0, h, new Color(0x08140e)));
        g2.fillRect(0, 0, w, h);
        int cell = Math.min(w / 7, h / 4);
        int left = (w - cell * 6) / 2;
        int top = (h - cell * 4) / 2;
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 6; col++) {
                g2.setColor((row + col) % 2 == 0 ? new Color(0xe8dcc0) : new Color(0x2f5d44));
                g2.fillRect(left + col * cell, top + row * cell, cell, cell);
            }
        }
        int[][] discs = {{0, 1, 0}, {0, 3, 0}, {1, 2, 0}, {3, 0, 1}, {2, 1, 1}, {3, 2, 1}};
        for (int[] disc : discs) {
            int x = left + disc[1] * cell + cell / 8;
            int y = top + disc[0] * cell + cell / 8;
            int size = cell * 3 / 4;
            g2.setColor(disc[2] == 0 ? new Color(0x151515) : new Color(0xf6f3e8));
            g2.fillOval(x, y, size, size);
            g2.setColor(new Color(0xd9a521));
            g2.setStroke(new BasicStroke(2f));
            g2.drawOval(x, y, size, size);
        }
    }
}
