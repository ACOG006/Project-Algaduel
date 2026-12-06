package algoduel.ui;

import algoduel.i18n.I18n;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/** One card on the home screen. Pressing it opens the game window (through GameLauncher). */
final class GameCard extends JComponent {

    private static final long serialVersionUID = 1L;

    private final GameType type;
    private boolean hover;
    private final Runnable languageListener = this::repaint;

    GameCard(GameType type) {
        this.type = type;
        setPreferredSize(new Dimension(200, 280));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent event) {
                hover = false;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent event) {
                GameLauncher.open(DeepLink.of(GameCard.this.type)); // the deep link
            }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        I18n.addListener(languageListener); // draw the title again in the new language
    }

    @Override
    public void removeNotify() {
        I18n.removeListener(languageListener);
        super.removeNotify();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();

        g2.setColor(Theme.PANEL);
        g2.fillRoundRect(0, 0, w - 1, h - 1, 22, 22);

        // picture, cut to the rounded top of the card
        int artHeight = h - 82;
        Graphics2D art = (Graphics2D) g2.create();
        art.clip(new RoundRectangle2D.Double(1, 1, w - 3, artHeight + 20, 22, 22));
        art.clipRect(0, 0, w, artHeight);
        GameArt.paint(art, type, w, artHeight);
        art.dispose();

        g2.setColor(hover ? Theme.GOLD : Theme.LINE);
        g2.setStroke(new BasicStroke(hover ? 2.5f : 1.2f));
        g2.drawRoundRect(1, 1, w - 3, h - 3, 22, 22);

        g2.setFont(Theme.font(Font.BOLD, 18));
        g2.setColor(Theme.TEXT);
        g2.drawString(type.title(), 16, h - 44);
        g2.setFont(Theme.font(Font.PLAIN, 12));
        g2.setColor(Theme.MUTED);
        g2.drawString(type.subtitle(), 16, h - 24);

        g2.dispose();
    }
}
