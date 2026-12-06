package algoduel.ui;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** The strip above and below the board: avatar, name, short status and the clock. The player to move gets a gold border. */
final class PlayerBar extends RoundPanel {

    private static final long serialVersionUID = 1L;

    /** Round avatar with one or two letters inside. */
    private static final class Avatar extends JComponent {
        private static final long serialVersionUID = 1L;
        private String text = "";

        Avatar() {
            setPreferredSize(new Dimension(44, 44));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(Theme.BG);
            g2.fillRoundRect(2, 2, 40, 40, 12, 12);
            g2.setColor(Theme.GOLD);
            g2.drawRoundRect(2, 2, 40, 40, 12, 12);
            g2.setFont(Theme.font(Font.BOLD, 15));
            FontMetrics metrics = g2.getFontMetrics();
            g2.drawString(text, (getWidth() - metrics.stringWidth(text)) / 2, (getHeight() + metrics.getAscent() - metrics.getDescent()) / 2);
            g2.dispose();
        }
    }

    private final Avatar avatar = new Avatar();
    private final JLabel name = Theme.label("", Font.BOLD, 15, Theme.TEXT);
    private final JLabel status = Theme.label("", Font.PLAIN, 12, Theme.MUTED);
    private final JLabel clock = Theme.label("", Font.BOLD, 22, Theme.TEXT);

    PlayerBar() {
        super(Theme.PANEL, Theme.LINE, 16);
        setLayout(new BorderLayout(12, 0));
        setBorder(new EmptyBorder(8, 12, 8, 16));

        JPanel texts = new JPanel(new BorderLayout());
        texts.setOpaque(false);
        texts.add(name, BorderLayout.CENTER);
        texts.add(status, BorderLayout.SOUTH);

        add(avatar, BorderLayout.WEST);
        add(texts, BorderLayout.CENTER);
        add(clock, BorderLayout.EAST);
    }

    /** Updates every part of the bar. */
    void show(String avatarText, String nameText, String statusText, String clockText, boolean active) {
        avatar.text = avatarText;
        avatar.repaint();
        name.setText(nameText);
        status.setText(statusText);
        clock.setText(clockText);
        clock.setForeground(active ? Theme.GOLD : Theme.TEXT);
        setBorderStyle(active ? Theme.GOLD : Theme.LINE, active ? 2.5f : 1f);
    }
}
