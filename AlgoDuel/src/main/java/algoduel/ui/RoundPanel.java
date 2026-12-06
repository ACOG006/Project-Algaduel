package algoduel.ui;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** A panel with rounded corners, a fill colour and a coloured border. */
class RoundPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private Color fill;
    private Color border;
    private float borderWidth = 1f;
    private final int arc;

    RoundPanel(Color fill, Color border, int arc) {
        this.fill = fill;
        this.border = border;
        this.arc = arc;
        setOpaque(false);
    }

    void setBorderStyle(Color color, float width) {
        this.border = color;
        this.borderWidth = width;
        repaint();
    }

    void setFill(Color color) {
        this.fill = color;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        g2.setColor(border);
        g2.setStroke(new java.awt.BasicStroke(borderWidth));
        int inset = Math.round(borderWidth / 2);
        g2.drawRoundRect(inset, inset, getWidth() - 1 - 2 * inset, getHeight() - 1 - 2 * inset, arc, arc);
        g2.dispose();
        super.paintComponent(g);
    }
}
