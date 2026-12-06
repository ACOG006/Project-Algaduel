package algoduel.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.font.GlyphVector;
import java.awt.geom.Rectangle2D;

/**
 * Draws chess pieces from the Unicode chess symbols of an installed font.
 * Each symbol is turned into an outline, so a white piece can be filled white and a black piece
 * dark with a gold edge, whatever the font looks like.
 */
final class PieceArt {

    /** The solid symbols, in the order of the piece numbers 1 (pawn) to 6 (king). */
    private static final String GLYPHS = " ♟♞♝♜♛♚";

    private static final String[] FONT_CANDIDATES = {
            "Segoe UI Symbol", "DejaVu Sans", "Noto Sans Symbols 2", "Noto Sans Symbols2",
            "Arial Unicode MS", "Apple Symbols", "FreeSerif", "Symbola", "Dialog"};

    private static Font baseFont;

    private PieceArt() {
    }

    /** The first installed font that can show the chess symbols. */
    private static synchronized Font font() {
        if (baseFont == null) {
            baseFont = new Font(Font.DIALOG, Font.PLAIN, 40);
            for (String name : FONT_CANDIDATES) {
                Font candidate = new Font(name, Font.PLAIN, 40);
                if (candidate.getFamily().equalsIgnoreCase(name) && candidate.canDisplay('♚')) {
                    baseFont = candidate;
                    break;
                }
            }
        }
        return baseFont;
    }

    /**
     * Draws one piece centred on (cx, cy).
     * @param piece positive = white, negative = black, size of the number = piece type
     * @param size  width of the square the piece stands on
     */
    static void draw(Graphics2D g2, int piece, double cx, double cy, double size) {
        int type = Math.abs(piece);
        if (type < 1 || type > 6) {
            return;
        }
        Font font = font().deriveFont((float) (size * 0.8));
        GlyphVector glyph = font.createGlyphVector(g2.getFontRenderContext(), String.valueOf(GLYPHS.charAt(type)));
        Rectangle2D bounds = glyph.getVisualBounds();
        Shape outline = glyph.getOutline((float) (cx - bounds.getCenterX()), (float) (cy - bounds.getCenterY()));

        boolean white = piece > 0;
        g2.setColor(white ? new Color(0xf6f3e8) : new Color(0x141414));
        g2.fill(outline);
        g2.setColor(white ? new Color(0x1b1b1b) : new Color(0xe0b030));
        g2.setStroke(new BasicStroke((float) Math.max(1.2, size / 34), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(outline);
    }
}
